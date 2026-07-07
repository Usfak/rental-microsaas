package com.rentalsaas.booking.entity;

import com.rentalsaas.inventory.entity.Item;
import com.rentalsaas.inventory.entity.ItemVariant;
import com.rentalsaas.organization.entity.Organization;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "availability_locks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvailabilityLock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_variant_id")
    private ItemVariant itemVariant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quote_id")
    private Quote quote;

    @Enumerated(EnumType.STRING)
    @Column(name = "lock_type", nullable = false, length = 50)
    private LockType lockType;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public UUID getOrganizationId() {
        return organization != null ? organization.getId() : null;
    }

    public UUID getItemId() {
        return item != null ? item.getId() : null;
    }

    public UUID getItemVariantId() {
        return itemVariant != null ? itemVariant.getId() : null;
    }

    public UUID getBookingId() {
        return booking != null ? booking.getId() : null;
    }

    public UUID getQuoteId() {
        return quote != null ? quote.getId() : null;
    }

    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isValid() {
        return lockType == LockType.BOOKING || (lockType == LockType.QUOTE_HOLD && !isExpired());
    }
}