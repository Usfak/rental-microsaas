package com.rentalsaas.booking.repository;

import com.rentalsaas.booking.entity.Booking;
import com.rentalsaas.booking.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {
    
    @Query("SELECT b FROM Booking b WHERE b.organization.id = :orgId AND b.deletedAt IS NULL")
    Page<Booking> findAllByOrganizationId(@Param("orgId") UUID organizationId, Pageable pageable);
    
    @Query("SELECT b FROM Booking b WHERE b.id = :id AND b.organization.id = :orgId AND b.deletedAt IS NULL")
    Optional<Booking> findByIdAndOrganizationId(@Param("id") UUID id, @Param("orgId") UUID organizationId);
    
    @Query("SELECT b FROM Booking b WHERE b.organization.id = :orgId " +
           "AND (:status IS NULL OR b.status = :status) " +
           "AND (:startDate IS NULL OR b.eventDate >= :startDate) " +
           "AND (:endDate IS NULL OR b.eventDate <= :endDate) " +
           "AND b.deletedAt IS NULL")
    Page<Booking> searchBookings(@Param("orgId") UUID organizationId,
                                 @Param("status") BookingStatus status,
                                 @Param("startDate") LocalDate startDate,
                                 @Param("endDate") LocalDate endDate,
                                 Pageable pageable);
    
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.organization.id = :orgId " +
           "AND b.status NOT IN ('CANCELED', 'COMPLETED') AND b.deletedAt IS NULL")
    long countActiveByOrganizationId(@Param("orgId") UUID organizationId);
    
    boolean existsByBookingNumber(String bookingNumber);
}