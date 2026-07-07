package com.rentalsaas.booking.service;

import com.rentalsaas.booking.dto.*;
import com.rentalsaas.booking.entity.AvailabilityLock;
import com.rentalsaas.booking.repository.AvailabilityLockRepository;
import com.rentalsaas.common.exception.ResourceNotFoundException;
import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.entity.Item;
import com.rentalsaas.inventory.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * CRITICAL: Availability Engine - The Heart of the Application
 * 
 * This service prevents inventory double-booking through:
 * 1. Real-time availability calculation
 * 2. Date range overlap detection
 * 3. Lock-based reservation system
 * 4. Concurrency safety with pessimistic locking
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AvailabilityEngine {

    private final ItemRepository itemRepository;
    private final AvailabilityLockRepository availabilityLockRepository;
    private final SecurityUtil securityUtil;

    /**
     * CRITICAL: Check if items are available for a date range
     * This is the core method that prevents double-booking
     * 
     * @param request Contains items, quantities, and date range
     * @return AvailabilityResponse with detailed availability info
     */
    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(AvailabilityRequest request) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        // Validate date range
        if (request.getStartDate().isAfter(request.getEndDate())) {
            return AvailabilityResponse.builder()
                    .available(false)
                    .message("Start date must be before or equal to end date")
                    .items(new ArrayList<>())
                    .build();
        }

        List<ItemAvailability> itemAvailabilities = new ArrayList<>();
        boolean allAvailable = true;

        // Check availability for each requested item
        for (ItemQuantityRequest itemRequest : request.getItems()) {
            ItemAvailability itemAvail = checkSingleItem(
                    itemRequest.getItemId(),
                    itemRequest.getVariantId(),
                    itemRequest.getQuantity(),
                    request.getStartDate(),
                    request.getEndDate(),
                    orgId,
                    request.getExcludeBookingId()
            );

            itemAvailabilities.add(itemAvail);

            if (!itemAvail.getIsAvailable()) {
                allAvailable = false;
            }
        }

        return AvailabilityResponse.builder()
                .available(allAvailable)
                .items(itemAvailabilities)
                .message(allAvailable ? "All items are available" : "Some items are not available")
                .build();
    }

    /**
     * CRITICAL: Check availability for a single item
     * 
     * Algorithm:
     * 1. Get base item quantity
     * 2. Calculate locked quantity for date range
     * 3. Available = Base - Locked
     * 4. Compare with requested quantity
     */
    private ItemAvailability checkSingleItem(
            UUID itemId,
            UUID variantId,
            Integer requestedQuantity,
            LocalDate startDate,
            LocalDate endDate,
            UUID organizationId,
            UUID excludeBookingId
    ) {
        // Get base item
        Item item = itemRepository.findByIdAndOrganizationId(itemId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        // CRITICAL: Calculate locked quantity for the date range
        int lockedQuantity = availabilityLockRepository.calculateLockedQuantity(
                itemId,
                variantId,
                startDate,
                endDate,
                organizationId,
                excludeBookingId
        );

        // Calculate available quantity
        // Available = Base Available - Locked
        int availableQuantity = item.getAvailableQuantity() - lockedQuantity;
        
        // Ensure non-negative
        availableQuantity = Math.max(0, availableQuantity);

        boolean isAvailable = availableQuantity >= requestedQuantity;

        // Get conflicts if not available
        List<AvailabilityConflict> conflicts = new ArrayList<>();
        if (!isAvailable) {
            conflicts = getConflicts(itemId, variantId, startDate, endDate, organizationId);
        }

        log.debug("Availability check - Item: {}, Requested: {}, Available: {}, Locked: {}, Result: {}", 
                item.getName(), requestedQuantity, availableQuantity, lockedQuantity, isAvailable);

        return ItemAvailability.builder()
                .itemId(itemId)
                .itemName(item.getName())
                .itemSku(item.getSku())
                .variantId(variantId)
                .requestedQuantity(requestedQuantity)
                .availableQuantity(availableQuantity)
                .totalQuantity(item.getTotalQuantity())
                .lockedQuantity(lockedQuantity)
                .isAvailable(isAvailable)
                .conflicts(conflicts)
                .build();
    }

    /**
     * Get all conflicts (overlapping bookings/quotes) for an item
     */
    private List<AvailabilityConflict> getConflicts(
            UUID itemId,
            UUID variantId,
            LocalDate startDate,
            LocalDate endDate,
            UUID organizationId
    ) {
        List<AvailabilityLock> overlappingLocks = availabilityLockRepository.findOverlappingLocks(
                itemId,
                variantId,
                startDate,
                endDate,
                organizationId
        );

        List<AvailabilityConflict> conflicts = new ArrayList<>();

        for (AvailabilityLock lock : overlappingLocks) {
            AvailabilityConflict conflict = AvailabilityConflict.builder()
                    .startDate(lock.getStartDate())
                    .endDate(lock.getEndDate())
                    .lockedQuantity(lock.getQuantity())
                    .build();

            if (lock.getBooking() != null) {
                conflict.setBookingId(lock.getBookingId());
                conflict.setBookingNumber(lock.getBooking().getBookingNumber());
                conflict.setCustomerName(lock.getBooking().getCustomerName());
                conflict.setStatus(lock.getBooking().getStatus().name());
            } else if (lock.getQuote() != null) {
                conflict.setQuoteId(lock.getQuoteId());
                conflict.setQuoteNumber(lock.getQuote().getQuoteNumber());
                conflict.setCustomerName(lock.getQuote().getCustomerName());
                conflict.setStatus(lock.getQuote().getStatus().name());
            }

            conflicts.add(conflict);
        }

        return conflicts;
    }

    /**
     * Check if a specific date range overlaps with another
     * Two ranges overlap if: NOT (range1.end < range2.start OR range1.start > range2.end)
     */
    public boolean dateRangesOverlap(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        return !(end1.isBefore(start2) || start1.isAfter(end2));
    }
}
