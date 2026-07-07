package com.rentalsaas.booking.service;

import com.rentalsaas.booking.dto.*;
import com.rentalsaas.booking.entity.*;
import com.rentalsaas.booking.repository.AvailabilityLockRepository;
import com.rentalsaas.booking.repository.BookingRepository;
import com.rentalsaas.common.exception.BusinessException;
import com.rentalsaas.common.exception.ConflictException;
import com.rentalsaas.common.exception.ResourceNotFoundException;
import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.entity.Item;
import com.rentalsaas.inventory.repository.ItemRepository;
import com.rentalsaas.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * CRITICAL: BookingService with Pessimistic Locking
 * 
 * This service creates bookings with automatic availability validation
 * and prevents race conditions through database-level locking
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ItemRepository itemRepository;
    private final AvailabilityLockRepository availabilityLockRepository;
    private final OrganizationRepository organizationRepository;
    private final AvailabilityEngine availabilityEngine;
    private final SecurityUtil securityUtil;

    @Transactional(readOnly = true)
    public Page<BookingDTO> getAllBookings(Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return bookingRepository.findAllByOrganizationId(orgId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public BookingDTO getBookingById(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Booking booking = bookingRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        return toDTO(booking);
    }

    /**
     * CRITICAL: Create booking with pessimistic locking to prevent double-booking
     * 
     * Steps:
     * 1. Lock all items being booked (FOR UPDATE)
     * 2. Check availability with current locks
     * 3. Create booking
     * 4. Create availability locks
     * 5. All in one transaction (atomic)
     */
    @Transactional
    public BookingDTO createBooking(CreateBookingRequest request) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        // Validate dates
        validateDates(request.getDeliveryDate(), request.getEventDate(), request.getPickupDate());

        // CRITICAL: Lock all items being booked (pessimistic locking)
        List<UUID> itemIds = request.getItems().stream()
                .map(ItemQuantityRequest::getItemId)
                .collect(Collectors.toList());
        
        List<Item> lockedItems = itemRepository.findByIdInForUpdate(itemIds, orgId);
        
        if (lockedItems.size() != itemIds.size()) {
            throw new ResourceNotFoundException("One or more items not found");
        }

        // Check availability with current locks
        AvailabilityRequest availabilityRequest = AvailabilityRequest.builder()
                .items(request.getItems())
                .startDate(request.getDeliveryDate())
                .endDate(request.getPickupDate())
                .build();

        AvailabilityResponse availabilityResponse = availabilityEngine.checkAvailability(availabilityRequest);

        if (!availabilityResponse.getAvailable()) {
            String conflictMessage = buildConflictMessage(availabilityResponse);
            throw new ConflictException("Items not available: " + conflictMessage);
        }

        // Generate booking number
        String bookingNumber = generateBookingNumber();

        // Create booking entity
        Booking booking = Booking.builder()
                .organization(organizationRepository.findById(orgId)
                        .orElseThrow(() -> new ResourceNotFoundException("Organization not found")))
                .bookingNumber(bookingNumber)
                .customerName(request.getCustomerName())
                .customerEmail(request.getCustomerEmail())
                .customerPhone(request.getCustomerPhone())
                .eventName(request.getEventName())
                .eventType(request.getEventType())
                .deliveryDate(request.getDeliveryDate())
                .eventDate(request.getEventDate())
                .pickupDate(request.getPickupDate())
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryCity(request.getDeliveryCity())
                .deliveryState(request.getDeliveryState())
                .deliveryPostalCode(request.getDeliveryPostalCode())
                .status(BookingStatus.DRAFT)
                .totalAmount(request.getTotalAmount())
                .depositAmount(request.getDepositAmount())
                .balanceAmount(calculateBalance(request.getTotalAmount(), request.getDepositAmount()))
                .paymentStatus(PaymentStatus.PENDING)
                .notes(request.getNotes())
                .internalNotes(request.getInternalNotes())
                .createdBy(securityUtil.getCurrentUser())
                .build();

        // Add booking items
        for (ItemQuantityRequest itemRequest : request.getItems()) {
            Item item = lockedItems.stream()
                    .filter(i -> i.getId().equals(itemRequest.getItemId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

            BigDecimal unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
            BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

            BookingItem bookingItem = BookingItem.builder()
                    .item(item)
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(unitPrice)
                    .totalPrice(totalPrice)
                    .build();

            booking.addItem(bookingItem);
        }

        booking = bookingRepository.save(booking);

        // Create availability locks (locks inventory for this booking)
        createAvailabilityLocks(booking);

        log.info("Created booking {} for organization {}", booking.getBookingNumber(), orgId);

        return toDTO(booking);
    }

    /**
     * Confirm a booking (changes status from DRAFT to CONFIRMED)
     */
    @Transactional
    public BookingDTO confirmBooking(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        Booking booking = bookingRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getStatus() != BookingStatus.DRAFT) {
            throw new BusinessException("Only draft bookings can be confirmed");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking = bookingRepository.save(booking);

        log.info("Confirmed booking {}", booking.getBookingNumber());

        return toDTO(booking);
    }

    /**
     * Cancel a booking (releases availability locks)
     */
    @Transactional
    public BookingDTO cancelBooking(UUID id, String reason) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        Booking booking = bookingRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getStatus() == BookingStatus.CANCELED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException("Booking already " + booking.getStatus().name().toLowerCase());
        }

        booking.setStatus(BookingStatus.CANCELED);
        booking.setInternalNotes((booking.getInternalNotes() != null ? booking.getInternalNotes() + "\n" : "") 
                + "Canceled: " + reason);
        booking = bookingRepository.save(booking);

        // Release availability locks
        availabilityLockRepository.deleteByBookingId(booking.getId());

        log.info("Canceled booking {} - Reason: {}", booking.getBookingNumber(), reason);

        return toDTO(booking);
    }

    /**
     * Create availability locks for a booking
     */
    private void createAvailabilityLocks(Booking booking) {
        for (BookingItem bookingItem : booking.getItems()) {
            AvailabilityLock lock = AvailabilityLock.builder()
                    .organization(booking.getOrganization())
                    .item(bookingItem.getItem())
                    .itemVariant(bookingItem.getItemVariant())
                    .booking(booking)
                    .lockType(LockType.BOOKING)
                    .quantity(bookingItem.getQuantity())
                    .startDate(booking.getDeliveryDate())
                    .endDate(booking.getPickupDate())
                    .build();

            availabilityLockRepository.save(lock);
        }

        log.debug("Created {} availability locks for booking {}", 
                booking.getItems().size(), booking.getBookingNumber());
    }

    private void validateDates(LocalDate deliveryDate, LocalDate eventDate, LocalDate pickupDate) {
        if (deliveryDate.isAfter(eventDate)) {
            throw new BusinessException("Delivery date must be before or equal to event date");
        }
        if (eventDate.isAfter(pickupDate)) {
            throw new BusinessException("Event date must be before or equal to pickup date");
        }
    }

    private String generateBookingNumber() {
        String prefix = "BK-" + LocalDate.now().getYear() + "-";
        long count = bookingRepository.count() + 1;
        return prefix + String.format("%04d", count);
    }

    private BigDecimal calculateBalance(BigDecimal total, BigDecimal deposit) {
        if (total == null) return BigDecimal.ZERO;
        if (deposit == null) return total;
        return total.subtract(deposit);
    }

    private String buildConflictMessage(AvailabilityResponse response) {
        return response.getItems().stream()
                .filter(item -> !item.getIsAvailable())
                .map(item -> item.getItemName() + " (requested: " + item.getRequestedQuantity() + 
                            ", available: " + item.getAvailableQuantity() + ")")
                .collect(Collectors.joining(", "));
    }

    private BookingDTO toDTO(Booking booking) {
        List<BookingItemDTO> itemDTOs = booking.getItems() != null ?
                booking.getItems().stream()
                        .map(this::toItemDTO)
                        .collect(Collectors.toList()) :
                new ArrayList<>();

        return BookingDTO.builder()
                .id(booking.getId())
                .bookingNumber(booking.getBookingNumber())
                .customerName(booking.getCustomerName())
                .customerEmail(booking.getCustomerEmail())
                .customerPhone(booking.getCustomerPhone())
                .eventName(booking.getEventName())
                .eventType(booking.getEventType())
                .deliveryDate(booking.getDeliveryDate())
                .eventDate(booking.getEventDate())
                .pickupDate(booking.getPickupDate())
                .deliveryAddress(booking.getDeliveryAddress())
                .deliveryCity(booking.getDeliveryCity())
                .deliveryState(booking.getDeliveryState())
                .deliveryPostalCode(booking.getDeliveryPostalCode())
                .status(booking.getStatus())
                .totalAmount(booking.getTotalAmount())
                .depositAmount(booking.getDepositAmount())
                .balanceAmount(booking.getBalanceAmount())
                .paymentStatus(booking.getPaymentStatus())
                .notes(booking.getNotes())
                .internalNotes(booking.getInternalNotes())
                .items(itemDTOs)
                .createdAt(booking.getCreatedAt())
                .updatedAt(booking.getUpdatedAt())
                .createdByName(booking.getCreatedBy() != null ? booking.getCreatedBy().getFullName() : null)
                .build();
    }

    private BookingItemDTO toItemDTO(BookingItem item) {
        return BookingItemDTO.builder()
                .id(item.getId())
                .itemId(item.getItemId())
                .itemName(item.getItem() != null ? item.getItem().getName() : null)
                .itemSku(item.getItem() != null ? item.getItem().getSku() : null)
                .variantId(item.getItemVariantId())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .totalPrice(item.getTotalPrice())
                .notes(item.getNotes())
                .build();
    }
}
