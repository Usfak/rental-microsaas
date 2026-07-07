package com.rentalsaas.booking.repository;

import com.rentalsaas.booking.entity.Quote;
import com.rentalsaas.booking.entity.QuoteStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuoteRepository extends JpaRepository<Quote, UUID> {
    
    @Query("SELECT q FROM Quote q WHERE q.organization.id = :orgId AND q.deletedAt IS NULL")
    Page<Quote> findAllByOrganizationId(@Param("orgId") UUID organizationId, Pageable pageable);
    
    @Query("SELECT q FROM Quote q WHERE q.id = :id AND q.organization.id = :orgId AND q.deletedAt IS NULL")
    Optional<Quote> findByIdAndOrganizationId(@Param("id") UUID id, @Param("orgId") UUID organizationId);
    
    @Query("SELECT q FROM Quote q WHERE q.organization.id = :orgId " +
           "AND (:status IS NULL OR q.status = :status) " +
           "AND q.deletedAt IS NULL")
    Page<Quote> searchQuotes(@Param("orgId") UUID organizationId,
                            @Param("status") QuoteStatus status,
    
    Long countByOrganizationIdAndCreatedAtAfter(UUID orgId, LocalDateTime startDate);

                            Pageable pageable);
    
    boolean existsByQuoteNumber(String quoteNumber);
}