package com.rentalsaas.inventory.service;

import com.rentalsaas.common.exception.BusinessException;
import com.rentalsaas.common.exception.ConflictException;
import com.rentalsaas.common.exception.ResourceNotFoundException;
import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.dto.ItemDTO;
import com.rentalsaas.inventory.dto.ItemVariantDTO;
import com.rentalsaas.inventory.entity.*;
import com.rentalsaas.inventory.repository.CategoryRepository;
import com.rentalsaas.inventory.repository.ItemRepository;
import com.rentalsaas.inventory.repository.ItemVariantRepository;
import com.rentalsaas.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ItemService {

    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final ItemVariantRepository itemVariantRepository;
    private final OrganizationRepository organizationRepository;
    private final InventoryTransactionService inventoryTransactionService;
    private final SecurityUtil securityUtil;

    @Transactional(readOnly = true)
    public Page<ItemDTO> getAllItems(Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return itemRepository.findAllByOrganizationId(orgId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<ItemDTO> searchItems(UUID categoryId, String search, Boolean isActive, Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return itemRepository.searchItems(orgId, categoryId, search, isActive, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ItemDTO getItemById(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Item item = itemRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        return toDTO(item);
    }

    @Transactional
    public ItemDTO createItem(ItemDTO dto) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        // Validate quantities
        validateQuantities(dto);
        
        // Check if SKU already exists
        if (dto.getSku() != null && itemRepository.existsBySkuAndOrganizationId(dto.getSku(), orgId)) {
            throw new ConflictException("Item with this SKU already exists");
        }

        Item item = Item.builder()
                .organization(organizationRepository.findById(orgId)
                        .orElseThrow(() -> new ResourceNotFoundException("Organization not found")))
                .name(dto.getName())
                .description(dto.getDescription())
                .sku(dto.getSku())
                .totalQuantity(dto.getTotalQuantity())
                .availableQuantity(dto.getTotalQuantity())
                .damagedQuantity(0)
                .lostQuantity(0)
                .underRepairQuantity(0)
                .unitPrice(dto.getUnitPrice())
                .replacementCost(dto.getReplacementCost())
                .isActive(dto.getIsActive() != null ? dto.getIsActive() : true)
                .imageUrl(dto.getImageUrl())
                .notes(dto.getNotes())
                .createdBy(securityUtil.getCurrentUser())
                .build();

        if (dto.getCategoryId() != null) {
            Category category = categoryRepository.findByIdAndOrganizationId(dto.getCategoryId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            item.setCategory(category);
        }

        item = itemRepository.save(item);

        // Create variants if provided
        if (dto.getVariants() != null && !dto.getVariants().isEmpty()) {
            for (ItemVariantDTO variantDTO : dto.getVariants()) {
                ItemVariant variant = ItemVariant.builder()
                        .item(item)
                        .variantName(variantDTO.getVariantName())
                        .variantType(variantDTO.getVariantType())
                        .sku(variantDTO.getSku())
                        .quantity(variantDTO.getQuantity())
                        .priceAdjustment(variantDTO.getPriceAdjustment())
                        .build();
                item.addVariant(variant);
            }
            item = itemRepository.save(item);
        }

        // Record inventory transaction
        if (item.getTotalQuantity() > 0) {
            inventoryTransactionService.recordTransaction(
                    item, TransactionType.ADDED, item.getTotalQuantity(),
                    0, item.getTotalQuantity(), "Initial inventory", null, null
            );
        }

        log.info("Created item: {} (SKU: {}) for organization: {}", item.getName(), item.getSku(), orgId);
        
        return toDTO(item);
    }

    @Transactional
    public ItemDTO updateItem(UUID id, ItemDTO dto) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        Item item = itemRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        // Check if new SKU conflicts with existing item
        if (dto.getSku() != null && !dto.getSku().equals(item.getSku()) &&
            itemRepository.existsBySkuAndOrganizationId(dto.getSku(), orgId)) {
            throw new ConflictException("Item with this SKU already exists"));
        }

        // Track quantity changes
        int oldQuantity = item.getTotalQuantity();
        int newQuantity = dto.getTotalQuantity();

        item.setName(dto.getName());
        item.setDescription(dto.getDescription());
        item.setSku(dto.getSku());
        item.setTotalQuantity(dto.getTotalQuantity());
        item.setAvailableQuantity(dto.getTotalQuantity() - item.getDamagedQuantity() - 
                item.getLostQuantity() - item.getUnderRepairQuantity());
        item.setUnitPrice(dto.getUnitPrice());
        item.setReplacementCost(dto.getReplacementCost());
        item.setIsActive(dto.getIsActive());
        item.setImageUrl(dto.getImageUrl());
        item.setNotes(dto.getNotes());
        item.setUpdatedBy(securityUtil.getCurrentUser());

        if (dto.getCategoryId() != null) {
            Category category = categoryRepository.findByIdAndOrganizationId(dto.getCategoryId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            item.setCategory(category);
        } else {
            item.setCategory(null);
        }

        item = itemRepository.save(item);

        // Record quantity adjustment if changed
        if (oldQuantity != newQuantity) {
            inventoryTransactionService.recordTransaction(
                    item, TransactionType.ADJUSTED, newQuantity - oldQuantity,
                    oldQuantity, newQuantity, "Quantity adjusted", null, null
            );
        }

        log.info("Updated item: {} for organization: {}", item.getId(), orgId);
        
        return toDTO(item);
    }

    @Transactional
    public void deleteItem(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        Item item = itemRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        item.softDelete();
        itemRepository.save(item);
        
        log.info("Deleted item: {} for organization: {}", id, orgId);
    }

    private void validateQuantities(ItemDTO dto) {
        int total = dto.getTotalQuantity();
        if (total < 0) {
            throw new BusinessException("Total quantity cannot be negative");
        }
    }

    private ItemDTO toDTO(Item item) {
        List<ItemVariantDTO> variantDTOs = item.getVariants() != null ?
                item.getVariants().stream()
                        .map(this::toVariantDTO)
                        .collect(Collectors.toList()) :
                new ArrayList<>();

        return ItemDTO.builder()
                .id(item.getId())
                .categoryId(item.getCategoryId())
                .categoryName(item.getCategory() != null ? item.getCategory().getName() : null)
                .name(item.getName())
                .description(item.getDescription())
                .sku(item.getSku())
                .totalQuantity(item.getTotalQuantity())
                .availableQuantity(item.getAvailableQuantity())
                .damagedQuantity(item.getDamagedQuantity())
                .lostQuantity(item.getLostQuantity())
                .underRepairQuantity(item.getUnderRepairQuantity())
                .unitPrice(item.getUnitPrice())
                .replacementCost(item.getReplacementCost())
                .isActive(item.getIsActive())
                .imageUrl(item.getImageUrl())
                .notes(item.getNotes())
                .variants(variantDTOs)
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .createdByName(item.getCreatedBy() != null ? item.getCreatedBy().getFullName() : null)
                .updatedByName(item.getUpdatedBy() != null ? item.getUpdatedBy().getFullName() : null)
                .build();
    }

    private ItemVariantDTO toVariantDTO(ItemVariant variant) {
        return ItemVariantDTO.builder()
                .id(variant.getId())
                .variantName(variant.getVariantName())
                .variantType(variant.getVariantType())
                .sku(variant.getSku())
                .quantity(variant.getQuantity())
                .priceAdjustment(variant.getPriceAdjustment())
                .build();
    }
}