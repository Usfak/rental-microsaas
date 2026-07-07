package com.rentalsaas.inventory.repository;

import com.rentalsaas.inventory.entity.InventoryTransaction;
import com.rentalsaas.inventory.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, UUID> {
    
    @Query("SELECT t FROM InventoryTransaction t WHERE t.item.id = :itemId ORDER BY t.createdAt DESC")
    Page<InventoryTransaction> findAllByItemId(@Param("itemId") UUID itemId, Pageable pageable);
    
    @Query("SELECT t FROM InventoryTransaction t WHERE t.organization.id = :orgId ORDER BY t.createdAt DESC")
    Page<InventoryTransaction> findAllByOrganizationId(@Param("orgId") UUID organizationId, Pageable pageable);
    
    @Query("SELECT t FROM InventoryTransaction t WHERE t.organization.id = :orgId " +
           "AND (:itemId IS NULL OR t.item.id = :itemId) " +
           "AND (:type IS NULL OR t.transactionType = :type) " +
           "ORDER BY t.createdAt DESC")
    Page<InventoryTransaction> searchTransactions(@Param("orgId") UUID organizationId,
                                                   @Param("itemId") UUID itemId,
                                                   @Param("type") TransactionType type,
                                                   Pageable pageable);
}