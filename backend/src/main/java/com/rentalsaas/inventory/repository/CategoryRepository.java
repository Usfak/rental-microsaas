package com.rentalsaas.inventory.repository;

import com.rentalsaas.inventory.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
    
    @Query("SELECT c FROM Category c WHERE c.organization.id = :orgId AND c.deletedAt IS NULL")
    List<Category> findAllByOrganizationId(@Param("orgId") UUID organizationId);
    
    @Query("SELECT c FROM Category c WHERE c.organization.id = :orgId AND c.deletedAt IS NULL")
    Page<Category> findAllByOrganizationId(@Param("orgId") UUID organizationId, Pageable pageable);
    
    @Query("SELECT c FROM Category c WHERE c.id = :id AND c.organization.id = :orgId AND c.deletedAt IS NULL")
    Optional<Category> findByIdAndOrganizationId(@Param("id") UUID id, @Param("orgId") UUID organizationId);
    
    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Category c " +
           "WHERE c.name = :name AND c.organization.id = :orgId AND c.deletedAt IS NULL")
    boolean existsByNameAndOrganizationId(@Param("name") String name, @Param("orgId") UUID organizationId);
}