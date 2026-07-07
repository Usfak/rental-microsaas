package com.rentalsaas.booking.repository;

import com.rentalsaas.booking.entity.AvailabilityLock;
import com.rentalsaas.booking.entity.LockType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AvailabilityLockRepository extends JpaRepository<AvailabilityLock, UUID> {
    
    /**
     * CRITICAL: Calculate total locked quantity for an item in a date range
     * Considers only valid locks (non-expired quote holds and active bookings)
     */
    @Query("SELECT COALESCE(SUM(al.quantity), 0) " +
           "FROM AvailabilityLock al " +
           "LEFT JOIN Booking b ON al.booking.id = b.id " +
           "WHERE al.item.id = :itemId " +
           "AND (:variantId IS NULL OR al.itemVariant.id = :variantId) " +
           "AND al.organization.id = :orgId " +
           "AND NOT (al.endDate < :startDate OR al.startDate > :endDate) " +
           "AND ( " +
           "  (al.lockType = 'BOOKING' AND (b.status NOT IN ('CANCELED', 'COMPLETED') OR b.status IS NULL)) " +
           "  OR " +
           "  (al.lockType = 'QUOTE_HOLD' AND al.expiresAt > CURRENT_TIMESTAMP) " +
           ") " +
           "AND (:excludeBookingId IS NULL OR al.booking.id != :excludeBookingId)")
    int calculateLockedQuantity(@Param("itemId") UUID itemId,
                               @Param("variantId") UUID variantId,
                               @Param("startDate") LocalDate startDate,
                               @Param("endDate") LocalDate endDate,
                               @Param("orgId") UUID organizationId,
                               @Param("excludeBookingId") UUID excludeBookingId);
    
    /**
     * CRITICAL: Get all overlapping locks for conflict detection
     */
    @Query("SELECT al FROM AvailabilityLock al " +
           "LEFT JOIN FETCH al.booking b " +
           "LEFT JOIN FETCH al.quote q " +
           "WHERE al.item.id = :itemId " +
           "AND (:variantId IS NULL OR al.itemVariant.id = :variantId) " +
           "AND al.organization.id = :orgId " +
           "AND NOT (al.endDate < :startDate OR al.startDate > :endDate) " +
           "AND ( " +
           "  (al.lockType = 'BOOKING' AND (b.status NOT IN ('CANCELED', 'COMPLETED') OR b.status IS NULL)) " +
           "  OR " +
           "  (al.lockType = 'QUOTE_HOLD' AND al.expiresAt > CURRENT_TIMESTAMP) " +
           ")")
    List<AvailabilityLock> findOverlappingLocks(@Param("itemId") UUID itemId,
                                                @Param("variantId") UUID variantId,
                                                @Param("startDate") LocalDate startDate,
                                                @Param("endDate") LocalDate endDate,
                                                @Param("orgId") UUID organizationId);
    
    /**
     * Find all locks for a specific booking
     */
    @Query("SELECT al FROM AvailabilityLock al WHERE al.booking.id = :bookingId")
    List<AvailabilityLock> findByBookingId(@Param("bookingId") UUID bookingId);
    
    /**
     * Find all locks for a specific quote
     */
    @Query("SELECT al FROM AvailabilityLock al WHERE al.quote.id = :quoteId")
    List<AvailabilityLock> findByQuoteId(@Param("quoteId") UUID quoteId);
    
    /**
     * Delete all locks for a booking
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM AvailabilityLock al WHERE al.booking.id = :bookingId")
    void deleteByBookingId(@Param("bookingId") UUID bookingId);
    
    /**
     * Delete all locks for a quote
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM AvailabilityLock al WHERE al.quote.id = :quoteId")
    void deleteByQuoteId(@Param("quoteId") UUID quoteId);
    
    /**
     * Find expired quote holds for cleanup
     */
    @Query("SELECT al FROM AvailabilityLock al " +
           "WHERE al.lockType = 'QUOTE_HOLD' " +
           "AND al.expiresAt < :now")
    List<AvailabilityLock> findExpiredQuoteHolds(@Param("now") LocalDateTime now);
    
    /**
     * Delete expired quote holds (scheduled cleanup)
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM AvailabilityLock al " +
           "WHERE al.lockType = 'QUOTE_HOLD' " +
           "AND al.expiresAt < :now")
    int deleteExpiredQuoteHolds(@Param("now") LocalDateTime now);
}