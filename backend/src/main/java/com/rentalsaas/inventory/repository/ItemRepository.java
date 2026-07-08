package com.rentalsaas.inventory.repository;

import com.rentalsaas.inventory.entity.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ItemRepository extends JpaRepository<Item, UUID> {
    
    @Query("SELECT i FROM Item i WHERE i.organization.id = :orgId AND i.deletedAt IS NULL")
    Page<Item> findAllByOrganizationId(@Param("orgId") UUID organizationId, Pageable pageable);
    
    @Query("SELECT i FROM Item i WHERE i.organization.id = :orgId " +
           "AND (:categoryId IS NULL OR i.category.id = :categoryId) " +
           "AND (:search IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:isActive IS NULL OR i.isActive = :isActive) " +
           "AND i.deletedAt IS NULL")
    Page<Item> searchItems(@Param("orgId") UUID organizationId,
                          @Param("categoryId") UUID categoryId,
                          @Param("search") String search,
                          @Param("isActive") Boolean isActive,
                          Pageable pageable);
    
    @Query("SELECT i FROM Item i WHERE i.id = :id AND i.organization.id = :orgId AND i.deletedAt IS NULL")
    Optional<Item> findByIdAndOrganizationId(@Param("id") UUID id, @Param("orgId") UUID organizationId);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.id = :id AND i.organization.id = :orgId AND i.deletedAt IS NULL")
    Optional<Item> findByIdAndOrganizationIdWithLock(@Param("id") UUID id, @Param("orgId") UUID organizationId);
    
    @Query("SELECT i FROM Item i WHERE i.sku = :sku AND i.organization.id = :orgId AND i.deletedAt IS NULL")
    Optional<Item> findBySkuAndOrganizationId(@Param("sku") String sku, @Param("orgId") UUID organizationId);
    
    boolean existsBySkuAndOrganizationId(String sku, UUID organizationId);
    
    @Query("SELECT i FROM Item i WHERE i.category.id = :categoryId AND i.deletedAt IS NULL")
    List<Item> findByCategoryId(@Param("categoryId") UUID categoryId);
    
    Long countByOrganizationId(UUID orgId);
    
    Long countByOrganizationIdAndIsActive(UUID orgId, boolean isActive);
}
