package com.rentalsaas.inventory.repository;

import com.rentalsaas.inventory.entity.ItemVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ItemVariantRepository extends JpaRepository<ItemVariant, UUID> {
    
    @Query("SELECT v FROM ItemVariant v WHERE v.item.id = :itemId")
    List<ItemVariant> findAllByItemId(@Param("itemId") UUID itemId);
    
    void deleteAllByItemId(UUID itemId);
}