# Availability Engine Design

## Overview

The Availability Engine is the **most critical component** of the rental management system. Its primary responsibility is to **prevent inventory double-booking** while providing real-time availability information to users.

---

## Core Requirements

1. **Zero Double-Bookings:** No item can be booked for overlapping date ranges beyond its available quantity
2. **Real-Time Checks:** Availability must be checked at the moment of booking creation
3. **Multi-Date Support:** Handle complex reservation windows (Delivery → Event → Pickup)
4. **Concurrency Safety:** Prevent race conditions when multiple users book simultaneously
5. **Quote Holds:** Temporarily reserve inventory for draft quotes
6. **Status Awareness:** Consider booking status (DRAFT, CONFIRMED, CANCELED)
7. **Damage Awareness:** Account for damaged/lost/under-repair inventory
8. **Fast Performance:** Availability checks must complete in < 500ms

---

## Data Model

### Items Table
```sql
items
├── total_quantity          -- Total owned
├── available_quantity      -- Currently available
├── damaged_quantity        -- Under repair
├── lost_quantity          -- Permanently lost
└── under_repair_quantity  -- Being repaired

Invariant: total_quantity = available_quantity + damaged_quantity + lost_quantity + under_repair_quantity
```

### Availability Locks Table
```sql
availability_locks
├── item_id               -- Which item
├── item_variant_id       -- Which variant (optional)
├── booking_id            -- Related booking (if confirmed)
├── quote_id              -- Related quote (if draft)
├── lock_type             -- BOOKING or QUOTE_HOLD
├── quantity              -- How many locked
├── start_date            -- Reservation start
├── end_date              -- Reservation end
└── expires_at            -- For quote holds (auto-release)

Purpose: Track all reservations (confirmed + draft holds)
```

---

## Availability Calculation Algorithm

### Step 1: Get Base Inventory
```java
Item item = itemRepository.findById(itemId);
int baseAvailableQuantity = item.getAvailableQuantity();
```

### Step 2: Get All Locks for Date Range
```sql
SELECT SUM(quantity) as locked_quantity
FROM availability_locks
WHERE item_id = :itemId
  AND organization_id = :orgId
  AND lock_type IN ('BOOKING', 'QUOTE_HOLD')
  AND NOT (end_date < :requestStartDate OR start_date > :requestEndDate)
  AND (
    (lock_type = 'BOOKING' AND booking_id IN (
      SELECT id FROM bookings WHERE status NOT IN ('CANCELED', 'COMPLETED')
    ))
    OR
    (lock_type = 'QUOTE_HOLD' AND expires_at > NOW())
  )
  AND (booking_id != :excludeBookingId) -- For editing existing bookings
```

### Step 3: Calculate Available Quantity
```java
int lockedQuantity = calculateLockedQuantity(itemId, startDate, endDate, excludeBookingId);
int availableForRequest = baseAvailableQuantity - lockedQuantity;
```

### Step 4: Check Availability
```java
boolean isAvailable = availableForRequest >= requestedQuantity;
```

---

## Concurrency Control Strategy

### Problem: Race Condition
```
User A: Check availability for 5 tents → Available ✅
User B: Check availability for 5 tents → Available ✅
User A: Book 5 tents → Success ✅
User B: Book 5 tents → Success ❌ (Only 8 tents exist!)
```

### Solution: Pessimistic Locking

**Approach 1: Database Row Locking (RECOMMENDED)**

```java
@Transactional
public Booking createBooking(CreateBookingRequest request) {
    // Step 1: Lock all items being booked (FOR UPDATE)
    List<Item> items = itemRepository.findByIdInForUpdate(request.getItemIds());
    
    // Step 2: Check availability with current lock
    AvailabilityResponse availability = availabilityEngine.checkAvailability(
        request.getItems(),
        request.getStartDate(),
        request.getEndDate()
    );
    
    if (!availability.isAvailable()) {
        throw new ConflictException("Items not available");
    }
    
    // Step 3: Create booking
    Booking booking = bookingMapper.toEntity(request);
    booking = bookingRepository.save(booking);
    
    // Step 4: Create availability locks
    for (BookingItem item : booking.getItems()) {
        AvailabilityLock lock = AvailabilityLock.builder()
            .itemId(item.getItemId())
            .bookingId(booking.getId())
            .lockType(LockType.BOOKING)
            .quantity(item.getQuantity())
            .startDate(booking.getDeliveryDate())
            .endDate(booking.getPickupDate())
            .build();
        availabilityLockRepository.save(lock);
    }
    
    // Step 5: Update item available quantities
    updateItemQuantities(booking);
    
    return booking;
}
```

**JPA Repository Method:**
```java
public interface ItemRepository extends JpaRepository<Item, UUID> {
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.id IN :ids")
    List<Item> findByIdInForUpdate(@Param("ids") List<UUID> ids);
}
```

**Approach 2: Database-Level Advisory Locks**

```java
@Repository
public class AvailabilityLockRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public void acquireLock(UUID itemId) {
        // PostgreSQL advisory lock
        entityManager.createNativeQuery(
            "SELECT pg_advisory_xact_lock(:lockId)"
        ).setParameter("lockId", itemId.hashCode()).getSingleResult();
    }
}
```

---

## Date Range Overlap Logic

### Overlap Detection

Two date ranges overlap if:
```
NOT (range1.end < range2.start OR range1.start > range2.end)
```

**Visual Examples:**

```
Existing:  |-------|
Request:        |-------|   ✅ OVERLAP

Existing:  |-------|
Request:              |-------| ❌ NO OVERLAP

Existing:      |-------|
Request:   |-------|         ✅ OVERLAP

Existing:  |-------------|
Request:     |-------|       ✅ OVERLAP (contained)
```

**SQL Implementation:**
```sql
WHERE NOT (end_date < :requestStartDate OR start_date > :requestEndDate)
```

---

## Booking Lifecycle & Availability

### Status Transitions & Inventory Impact

```
DRAFT
  ↓ (No inventory locked yet)
CONFIRMED
  ↓ (Inventory locked via availability_locks)
DELIVERED
  ↓ (Items physically out)
IN_USE
  ↓ (Event happening)
PICKED_UP
  ↓ (Items returned, inspect for damage)
COMPLETED
  ↓ (Availability lock released)

CANCELED
  ↓ (Availability lock released immediately)
```

### Inventory Updates on Status Change

**1. DRAFT → CONFIRMED**
```java
// Create availability locks
createAvailabilityLocks(booking);
```

**2. CONFIRMED → DELIVERED**
```java
// Inventory already locked, no change needed
```

**3. PICKED_UP → COMPLETED**
```java
// Release availability locks
deleteAvailabilityLocks(booking);
```

**4. Any Status → CANCELED**
```java
// Release availability locks immediately
deleteAvailabilityLocks(booking);
```

---

## Quote Hold Management

### Quote Hold Lifecycle

1. **User creates quote** → Check availability
2. **If available** → Create temporary locks with expiration
3. **Quote expires** → Locks auto-released
4. **Quote converted to booking** → Locks updated from QUOTE_HOLD to BOOKING

### Implementation

```java
@Transactional
public Quote createQuote(CreateQuoteRequest request) {
    // Check availability
    AvailabilityResponse availability = availabilityEngine.checkAvailability(...);
    
    if (!availability.isAvailable()) {
        throw new ConflictException("Items not available");
    }
    
    // Create quote
    Quote quote = quoteRepository.save(...);
    
    // Create temporary locks (expires in 7 days)
    for (QuoteItem item : quote.getItems()) {
        AvailabilityLock lock = AvailabilityLock.builder()
            .itemId(item.getItemId())
            .quoteId(quote.getId())
            .lockType(LockType.QUOTE_HOLD)
            .quantity(item.getQuantity())
            .startDate(quote.getDeliveryDate())
            .endDate(quote.getPickupDate())
            .expiresAt(LocalDateTime.now().plusDays(7))
            .build();
        availabilityLockRepository.save(lock);
    }
    
    return quote;
}
```

### Expired Lock Cleanup (Scheduled Job)

```java
@Scheduled(cron = "0 0 * * * *") // Every hour
public void cleanupExpiredLocks() {
    LocalDateTime now = LocalDateTime.now();
    
    List<AvailabilityLock> expiredLocks = availabilityLockRepository
        .findByLockTypeAndExpiresAtBefore(LockType.QUOTE_HOLD, now);
    
    availabilityLockRepository.deleteAll(expiredLocks);
    
    log.info("Cleaned up {} expired quote holds", expiredLocks.size());
}
```

---

## API Contract: Check Availability

### Request
```json
POST /api/v1/availability/check

{
  "items": [
    {
      "itemId": "uuid",
      "variantId": "uuid",
      "quantity": 5
    }
  ],
  "startDate": "2025-08-20",
  "endDate": "2025-08-22",
  "excludeBookingId": "uuid" // Optional: for editing
}
```

### Response: Available
```json
{
  "success": true,
  "data": {
    "available": true,
    "items": [
      {
        "itemId": "uuid",
        "itemName": "20x20 White Tent",
        "requestedQuantity": 5,
        "availableQuantity": 7,
        "totalQuantity": 10,
        "lockedQuantity": 3,
        "isAvailable": true,
        "conflicts": []
      }
    ]
  }
}
```

### Response: Not Available
```json
{
  "success": true,
  "data": {
    "available": false,
    "items": [
      {
        "itemId": "uuid",
        "itemName": "Folding Chair",
        "requestedQuantity": 100,
        "availableQuantity": 45,
        "totalQuantity": 200,
        "lockedQuantity": 155,
        "isAvailable": false,
        "conflicts": [
          {
            "bookingId": "uuid",
            "bookingNumber": "BK-2025-042",
            "customerName": "Smith Wedding",
            "startDate": "2025-08-20",
            "endDate": "2025-08-21",
            "lockedQuantity": 100,
            "status": "CONFIRMED"
          },
          {
            "quoteId": "uuid",
            "quoteNumber": "QT-2025-015",
            "customerName": "Johnson Party",
            "startDate": "2025-08-21",
            "endDate": "2025-08-22",
            "lockedQuantity": 50,
            "expiresAt": "2025-08-18T23:59:59Z"
          }
        ]
      }
    ]
  }
}
```

---

## Service Layer Implementation

### AvailabilityEngine.java

```java
@Service
@RequiredArgsConstructor
public class AvailabilityEngine {
    
    private final ItemRepository itemRepository;
    private final AvailabilityLockRepository availabilityLockRepository;
    private final BookingRepository bookingRepository;
    
    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(AvailabilityRequest request) {
        
        List<ItemAvailability> itemAvailabilities = new ArrayList<>();
        boolean allAvailable = true;
        
        for (ItemQuantityRequest itemRequest : request.getItems()) {
            ItemAvailability itemAvail = checkSingleItem(
                itemRequest.getItemId(),
                itemRequest.getVariantId(),
                itemRequest.getQuantity(),
                request.getStartDate(),
                request.getEndDate(),
                request.getExcludeBookingId()
            );
            
            itemAvailabilities.add(itemAvail);
            
            if (!itemAvail.isAvailable()) {
                allAvailable = false;
            }
        }
        
        return AvailabilityResponse.builder()
            .available(allAvailable)
            .items(itemAvailabilities)
            .build();
    }
    
    private ItemAvailability checkSingleItem(
        UUID itemId,
        UUID variantId,
        int requestedQuantity,
        LocalDate startDate,
        LocalDate endDate,
        UUID excludeBookingId
    ) {
        // Get base item
        Item item = itemRepository.findById(itemId)
            .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        
        // Calculate locked quantity for date range
        int lockedQuantity = calculateLockedQuantity(
            itemId,
            variantId,
            startDate,
            endDate,
            excludeBookingId
        );
        
        // Available = Base - Locked
        int availableQuantity = item.getAvailableQuantity() - lockedQuantity;
        boolean isAvailable = availableQuantity >= requestedQuantity;
        
        // Get conflicts if not available
        List<AvailabilityConflict> conflicts = new ArrayList<>();
        if (!isAvailable) {
            conflicts = getConflicts(itemId, variantId, startDate, endDate);
        }
        
        return ItemAvailability.builder()
            .itemId(itemId)
            .itemName(item.getName())
            .variantId(variantId)
            .requestedQuantity(requestedQuantity)
            .availableQuantity(availableQuantity)
            .totalQuantity(item.getTotalQuantity())
            .lockedQuantity(lockedQuantity)
            .isAvailable(isAvailable)
            .conflicts(conflicts)
            .build();
    }
    
    private int calculateLockedQuantity(
        UUID itemId,
        UUID variantId,
        LocalDate startDate,
        LocalDate endDate,
        UUID excludeBookingId
    ) {
        return availabilityLockRepository.calculateLockedQuantity(
            itemId,
            variantId,
            startDate,
            endDate,
            excludeBookingId
        );
    }
    
    private List<AvailabilityConflict> getConflicts(
        UUID itemId,
        UUID variantId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        List<AvailabilityLock> overlappingLocks = 
            availabilityLockRepository.findOverlappingLocks(
                itemId,
                variantId,
                startDate,
                endDate
            );
        
        return overlappingLocks.stream()
            .map(this::toConflict)
            .collect(Collectors.toList());
    }
    
    private AvailabilityConflict toConflict(AvailabilityLock lock) {
        if (lock.getLockType() == LockType.BOOKING) {
            Booking booking = bookingRepository.findById(lock.getBookingId()).orElse(null);
            return AvailabilityConflict.forBooking(booking, lock);
        } else {
            Quote quote = quoteRepository.findById(lock.getQuoteId()).orElse(null);
            return AvailabilityConflict.forQuote(quote, lock);
        }
    }
}
```

### AvailabilityLockRepository.java

```java
@Repository
public interface AvailabilityLockRepository extends JpaRepository<AvailabilityLock, UUID> {
    
    @Query("""
        SELECT COALESCE(SUM(al.quantity), 0)
        FROM AvailabilityLock al
        LEFT JOIN Booking b ON al.bookingId = b.id
        WHERE al.itemId = :itemId
          AND (:variantId IS NULL OR al.itemVariantId = :variantId)
          AND al.organizationId = :#{@securityUtil.getCurrentOrganizationId()}
          AND NOT (al.endDate < :startDate OR al.startDate > :endDate)
          AND (
            (al.lockType = 'BOOKING' AND b.status NOT IN ('CANCELED', 'COMPLETED'))
            OR
            (al.lockType = 'QUOTE_HOLD' AND al.expiresAt > CURRENT_TIMESTAMP)
          )
          AND (:excludeBookingId IS NULL OR al.bookingId != :excludeBookingId)
    """)
    int calculateLockedQuantity(
        @Param("itemId") UUID itemId,
        @Param("variantId") UUID variantId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("excludeBookingId") UUID excludeBookingId
    );
    
    @Query("""
        SELECT al
        FROM AvailabilityLock al
        LEFT JOIN Booking b ON al.bookingId = b.id
        WHERE al.itemId = :itemId
          AND (:variantId IS NULL OR al.itemVariantId = :variantId)
          AND NOT (al.endDate < :startDate OR al.startDate > :endDate)
          AND (
            (al.lockType = 'BOOKING' AND b.status NOT IN ('CANCELED', 'COMPLETED'))
            OR
            (al.lockType = 'QUOTE_HOLD' AND al.expiresAt > CURRENT_TIMESTAMP)
          )
    """)
    List<AvailabilityLock> findOverlappingLocks(
        @Param("itemId") UUID itemId,
        @Param("variantId") UUID variantId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
    
    List<AvailabilityLock> findByLockTypeAndExpiresAtBefore(
        LockType lockType,
        LocalDateTime expiresAt
    );
    
    void deleteByBookingId(UUID bookingId);
    void deleteByQuoteId(UUID quoteId);
}
```

---

## Performance Optimization

### 1. Database Indexes
```sql
-- Critical for performance
CREATE INDEX idx_availability_locks_item_dates 
ON availability_locks(item_id, start_date, end_date);

CREATE INDEX idx_availability_locks_org_item 
ON availability_locks(organization_id, item_id);

CREATE INDEX idx_availability_locks_expires 
ON availability_locks(expires_at) 
WHERE lock_type = 'QUOTE_HOLD';
```

### 2. Query Optimization
- Use covering indexes
- Avoid N+1 queries with JOIN FETCH
- Batch availability checks for multiple items

### 3. Caching (Optional)
```java
@Cacheable(value = "item-availability", key = "#itemId + '-' + #startDate + '-' + #endDate")
public int getAvailableQuantity(UUID itemId, LocalDate startDate, LocalDate endDate) {
    // ...
}

// Invalidate on booking creation/update
@CacheEvict(value = "item-availability", allEntries = true)
public Booking createBooking(...) {
    // ...
}
```

---

## Testing Strategy

### Unit Tests
```java
@Test
void testAvailabilityCalculation_NoConflicts() {
    // Given: Item with 10 quantity, no existing locks
    // When: Check availability for 5
    // Then: Should be available
}

@Test
void testAvailabilityCalculation_WithConflicts() {
    // Given: Item with 10 quantity, 8 already locked
    // When: Check availability for 5
    // Then: Should not be available
}

@Test
void testDateRangeOverlap_ExactMatch() {
    // Test exact date overlap
}

@Test
void testDateRangeOverlap_Partial() {
    // Test partial overlap
}
```

### Integration Tests
```java
@Test
@Transactional
void testConcurrentBooking_PreventDoubleBooking() {
    // Simulate two users booking same item simultaneously
    // Use CountDownLatch to coordinate threads
    // Verify only one succeeds
}
```

### Load Tests
- Simulate 100 concurrent availability checks
- Measure response time (should be < 500ms)
- Verify database lock contention

---

## Monitoring & Alerts

### Metrics to Track
1. **Availability Check Latency:** p50, p95, p99
2. **Lock Contention:** Database lock wait events
3. **Failed Bookings:** Due to availability conflicts
4. **Expired Lock Cleanup:** Number of locks cleaned per run

### Alerts
1. **High Latency:** Availability checks > 1 second
2. **Double Booking:** Should NEVER happen (critical alert)
3. **Deadlocks:** Database deadlock detection

---

## Edge Cases & Handling

### 1. Same-Day Delivery & Pickup
```java
// Ensure delivery_date <= event_date <= pickup_date
if (deliveryDate.isAfter(pickupDate)) {
    throw new ValidationException("Invalid date range");
}
```

### 2. Editing Existing Booking
```java
// Exclude current booking from availability check
availabilityEngine.checkAvailability(..., excludeBookingId);
```

### 3. Partial Availability
```java
// Return partial availability info
if (requestedQuantity > availableQuantity) {
    return ItemAvailability.builder()
        .isAvailable(false)
        .availableQuantity(availableQuantity)
        .message("Only " + availableQuantity + " available")
        .build();
}
```

### 4. Quote Expiration Extension
```java
@Transactional
public void extendQuoteHold(UUID quoteId, int additionalDays) {
    List<AvailabilityLock> locks = availabilityLockRepository.findByQuoteId(quoteId);
    locks.forEach(lock -> {
        lock.setExpiresAt(lock.getExpiresAt().plusDays(additionalDays));
    });
    availabilityLockRepository.saveAll(locks);
}
```

---

## Summary

The Availability Engine is built on these principles:

1. **Database-Level Locking:** Prevent race conditions at the source
2. **Explicit Lock Tracking:** availability_locks table for transparency
3. **Status-Aware:** Consider booking/quote status in calculations
4. **Performance-Optimized:** Proper indexing and query optimization
5. **Fail-Safe:** Better to reject a booking than double-book

**Golden Rule:** When in doubt, reject the booking. False negatives (rejecting available items) are better than false positives (allowing double-bookings).
