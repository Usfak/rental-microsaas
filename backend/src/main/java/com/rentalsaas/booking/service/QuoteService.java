package com.rentalsaas.booking.service;

import com.rentalsaas.booking.dto.QuoteDTO;
import com.rentalsaas.booking.dto.QuoteItemDTO;
import com.rentalsaas.booking.entity.*;
import com.rentalsaas.booking.repository.AvailabilityLockRepository;
import com.rentalsaas.booking.repository.BookingRepository;
import com.rentalsaas.booking.repository.QuoteRepository;
import com.rentalsaas.common.exception.ConflictException;
import com.rentalsaas.common.exception.ResourceNotFoundException;
import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.entity.Item;
import com.rentalsaas.inventory.repository.ItemRepository;
import com.rentalsaas.organization.entity.Organization;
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
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuoteService {

    private final QuoteRepository quoteRepository;
    private final ItemRepository itemRepository;
    private final OrganizationRepository organizationRepository;
    private final BookingRepository bookingRepository;
    private final AvailabilityLockRepository availabilityLockRepository;
    private final SecurityUtil securityUtil;

    @Transactional
    public QuoteDTO createQuote(QuoteDTO quoteDTO) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        UUID userId = securityUtil.getCurrentUserId();
        
        Organization organization = organizationRepository.findById(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        // Generate quote number
        String quoteNumber = generateQuoteNumber(orgId);
        
        // Build quote entity
        Quote quote = Quote.builder()
            .organization(organization)
            .quoteNumber(quoteNumber)
            .customerName(quoteDTO.getCustomerName())
            .customerEmail(quoteDTO.getCustomerEmail())
            .customerPhone(quoteDTO.getCustomerPhone())
            .eventName(quoteDTO.getEventName())
            .eventDate(quoteDTO.getEventDate())
            .deliveryDate(quoteDTO.getDeliveryDate())
            .pickupDate(quoteDTO.getPickupDate())
            .status(QuoteStatus.DRAFT)
            .validUntil(quoteDTO.getValidUntil() != null ? quoteDTO.getValidUntil() : LocalDate.now().plusDays(30))
            .notes(quoteDTO.getNotes())
            .build();

        // Add quote items
        BigDecimal totalAmount = BigDecimal.ZERO;
        if (quoteDTO.getItems() != null && !quoteDTO.getItems().isEmpty()) {
            for (QuoteItemDTO itemDTO : quoteDTO.getItems()) {
                Item item = itemRepository.findByIdAndOrganizationId(itemDTO.getItemId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + itemDTO.getItemId()));

                QuoteItem quoteItem = QuoteItem.builder()
                    .item(item)
                    .quantity(itemDTO.getQuantity())
                    .unitPrice(itemDTO.getUnitPrice() != null ? itemDTO.getUnitPrice() : item.getUnitPrice())
                    .notes(itemDTO.getNotes())
                    .build();
                
                // Calculate total price
                quoteItem.setTotalPrice(quoteItem.getUnitPrice().multiply(new BigDecimal(quoteItem.getQuantity())));
                totalAmount = totalAmount.add(quoteItem.getTotalPrice());
                
                quote.addItem(quoteItem);
            }
        }
        
        quote.setTotalAmount(totalAmount);
        quote = quoteRepository.save(quote);
        
        log.info("Created quote {} for organization {}", quoteNumber, organization.getName());
        
        return toDTO(quote);
    }

    @Transactional(readOnly = true)
    public QuoteDTO getQuoteById(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Quote quote = quoteRepository.findByIdAndOrganizationId(id, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Quote not found"));
        return toDTO(quote);
    }

    @Transactional(readOnly = true)
    public Page<QuoteDTO> getAllQuotes(Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return quoteRepository.findAllByOrganizationId(orgId, pageable)
            .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<QuoteDTO> searchQuotes(QuoteStatus status, Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return quoteRepository.searchQuotes(orgId, status, pageable)
            .map(this::toDTO);
    }

    @Transactional
    public QuoteDTO updateQuote(UUID id, QuoteDTO quoteDTO) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Quote quote = quoteRepository.findByIdAndOrganizationId(id, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Quote not found"));

        // Check if quote can be updated
        if (quote.getStatus() == QuoteStatus.CONVERTED) {
            throw new ConflictException("Cannot update a converted quote");
        }

        // Update basic fields
        quote.setCustomerName(quoteDTO.getCustomerName());
        quote.setCustomerEmail(quoteDTO.getCustomerEmail());
        quote.setCustomerPhone(quoteDTO.getCustomerPhone());
        quote.setEventName(quoteDTO.getEventName());
        quote.setEventDate(quoteDTO.getEventDate());
        quote.setDeliveryDate(quoteDTO.getDeliveryDate());
        quote.setPickupDate(quoteDTO.getPickupDate());
        quote.setNotes(quoteDTO.getNotes());
        quote.setValidUntil(quoteDTO.getValidUntil());

        // Update items if provided
        if (quoteDTO.getItems() != null) {
            // Remove old items
            quote.getItems().clear();
            
            // Add new items
            BigDecimal totalAmount = BigDecimal.ZERO;
            for (QuoteItemDTO itemDTO : quoteDTO.getItems()) {
                Item item = itemRepository.findByIdAndOrganizationId(itemDTO.getItemId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + itemDTO.getItemId()));

                QuoteItem quoteItem = QuoteItem.builder()
                    .item(item)
                    .quantity(itemDTO.getQuantity())
                    .unitPrice(itemDTO.getUnitPrice() != null ? itemDTO.getUnitPrice() : item.getUnitPrice())
                    .notes(itemDTO.getNotes())
                    .build();
                
                quoteItem.setTotalPrice(quoteItem.getUnitPrice().multiply(new BigDecimal(quoteItem.getQuantity())));
                totalAmount = totalAmount.add(quoteItem.getTotalPrice());
                
                quote.addItem(quoteItem);
            }
            quote.setTotalAmount(totalAmount);
        }

        quote = quoteRepository.save(quote);
        log.info("Updated quote {}", quote.getQuoteNumber());
        
        return toDTO(quote);
    }

    @Transactional
    public QuoteDTO updateQuoteStatus(UUID id, QuoteStatus newStatus) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Quote quote = quoteRepository.findByIdAndOrganizationId(id, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Quote not found"));

        // Validate status transition
        validateStatusTransition(quote.getStatus(), newStatus);

        quote.setStatus(newStatus);
        quote = quoteRepository.save(quote);
        
        log.info("Updated quote {} status to {}", quote.getQuoteNumber(), newStatus);
        
        return toDTO(quote);
    }

    @Transactional
    public void deleteQuote(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Quote quote = quoteRepository.findByIdAndOrganizationId(id, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Quote not found"));

        if (quote.getStatus() == QuoteStatus.CONVERTED) {
            throw new ConflictException("Cannot delete a converted quote");
        }

        // Release any availability locks
        availabilityLockRepository.deleteByQuoteId(id);

        // Soft delete
        quote.setDeletedAt(LocalDateTime.now());
        quoteRepository.save(quote);
        
        log.info("Deleted quote {}", quote.getQuoteNumber());
    }

    @Transactional
    public QuoteDTO convertToBooking(UUID quoteId) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Quote quote = quoteRepository.findByIdAndOrganizationId(quoteId, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Quote not found"));

        if (quote.getStatus() == QuoteStatus.CONVERTED) {
            throw new ConflictException("Quote already converted to booking");
        }

        if (quote.getStatus() == QuoteStatus.EXPIRED) {
            throw new ConflictException("Cannot convert expired quote");
        }

        // Create booking from quote
        Booking booking = Booking.builder()
            .organization(quote.getOrganization())
            .bookingNumber(generateBookingNumber(orgId))
            .customerName(quote.getCustomerName())
            .customerEmail(quote.getCustomerEmail())
            .customerPhone(quote.getCustomerPhone())
            .eventName(quote.getEventName())
            .deliveryDate(quote.getDeliveryDate())
            .eventDate(quote.getEventDate())
            .pickupDate(quote.getPickupDate())
            .status(BookingStatus.CONFIRMED)
            .totalAmount(quote.getTotalAmount())
            .notes(quote.getNotes())
            .build();

        // Add booking items from quote items
        for (QuoteItem quoteItem : quote.getItems()) {
            BookingItem bookingItem = BookingItem.builder()
                .item(quoteItem.getItem())
                .quantity(quoteItem.getQuantity())
                .unitPrice(quoteItem.getUnitPrice())
                .totalPrice(quoteItem.getTotalPrice())
                .notes(quoteItem.getNotes())
                .build();
            booking.addItem(bookingItem);
        }

        booking = bookingRepository.save(booking);

        // Update quote status
        quote.setStatus(QuoteStatus.CONVERTED);
        quote.setConvertedToBooking(booking);
        quoteRepository.save(quote);

        // Convert availability locks from quote to booking
        List<AvailabilityLock> quoteLocks = availabilityLockRepository.findByQuoteId(quoteId);
        for (AvailabilityLock lock : quoteLocks) {
            lock.setBooking(booking);
            lock.setQuote(null);
            lock.setLockType(LockType.BOOKING);
        }
        availabilityLockRepository.saveAll(quoteLocks);

        log.info("Converted quote {} to booking {}", quote.getQuoteNumber(), booking.getBookingNumber());
        
        return toDTO(quote);
    }

    private String generateQuoteNumber(UUID orgId) {
        String prefix = "QT";
        String timestamp = String.valueOf(System.currentTimeMillis()).substring(7);
        String random = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return prefix + "-" + timestamp + "-" + random;
    }

    private String generateBookingNumber(UUID orgId) {
        String prefix = "BK";
        String timestamp = String.valueOf(System.currentTimeMillis()).substring(7);
        String random = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return prefix + "-" + timestamp + "-" + random;
    }

    private void validateStatusTransition(QuoteStatus currentStatus, QuoteStatus newStatus) {
        if (currentStatus == QuoteStatus.CONVERTED) {
            throw new ConflictException("Cannot change status of a converted quote");
        }
        
        // Add more validation rules as needed
    }

    private QuoteDTO toDTO(Quote quote) {
        List<QuoteItemDTO> itemDTOs = quote.getItems().stream()
            .map(this::toItemDTO)
            .collect(Collectors.toList());

        return QuoteDTO.builder()
            .id(quote.getId())
            .quoteNumber(quote.getQuoteNumber())
            .customerName(quote.getCustomerName())
            .customerEmail(quote.getCustomerEmail())
            .customerPhone(quote.getCustomerPhone())
            .eventName(quote.getEventName())
            .eventDate(quote.getEventDate())
            .deliveryDate(quote.getDeliveryDate())
            .pickupDate(quote.getPickupDate())
            .status(quote.getStatus())
            .totalAmount(quote.getTotalAmount())
            .validUntil(quote.getValidUntil())
            .convertedToBookingId(quote.getConvertedToBooking() != null ? quote.getConvertedToBooking().getId() : null)
            .notes(quote.getNotes())
            .items(itemDTOs)
            .createdAt(quote.getCreatedAt())
            .updatedAt(quote.getUpdatedAt())
            .createdByName(quote.getCreatedBy() != null ? 
                quote.getCreatedBy().getFirstName() + " " + quote.getCreatedBy().getLastName() : null)
            .build();
    }

    private QuoteItemDTO toItemDTO(QuoteItem item) {
        return QuoteItemDTO.builder()
            .id(item.getId())
            .itemId(item.getItem().getId())
            .itemName(item.getItem().getName())
            .itemSku(item.getItem().getSku())
            .variantId(item.getItemVariant() != null ? item.getItemVariant().getId() : null)
            .variantName(item.getItemVariant() != null ? item.getItemVariant().getVariantName() : null)
            .quantity(item.getQuantity())
            .unitPrice(item.getUnitPrice())
            .totalPrice(item.getTotalPrice())
            .notes(item.getNotes())
            .build();
    }
}
