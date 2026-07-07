package com.rentalsaas.inventory.service;

import com.rentalsaas.common.exception.ConflictException;
import com.rentalsaas.common.exception.ResourceNotFoundException;
import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.dto.CategoryDTO;
import com.rentalsaas.inventory.entity.Category;
import com.rentalsaas.inventory.repository.CategoryRepository;
import com.rentalsaas.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final OrganizationRepository organizationRepository;
    private final SecurityUtil securityUtil;

    @Transactional(readOnly = true)
    public List<CategoryDTO> getAllCategories() {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return categoryRepository.findAllByOrganizationId(orgId)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<CategoryDTO> getAllCategories(Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return categoryRepository.findAllByOrganizationId(orgId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public CategoryDTO getCategoryById(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        Category category = categoryRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        return toDTO(category);
    }

    @Transactional
    public CategoryDTO createCategory(CategoryDTO dto) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        // Check if category name already exists
        if (categoryRepository.existsByNameAndOrganizationId(dto.getName(), orgId)) {
            throw new ConflictException("Category with this name already exists");
        }

        Category category = Category.builder()
                .organization(organizationRepository.findById(orgId)
                        .orElseThrow(() -> new ResourceNotFoundException("Organization not found")))
                .name(dto.getName())
                .description(dto.getDescription())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .isActive(dto.getIsActive() != null ? dto.getIsActive() : true)
                .createdBy(securityUtil.getCurrentUser())
                .build();

        if (dto.getParentCategoryId() != null) {
            Category parent = categoryRepository.findByIdAndOrganizationId(dto.getParentCategoryId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
            category.setParentCategory(parent);
        }

        category = categoryRepository.save(category);
        log.info("Created category: {} for organization: {}", category.getName(), orgId);
        
        return toDTO(category);
    }

    @Transactional
    public CategoryDTO updateCategory(UUID id, CategoryDTO dto) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        Category category = categoryRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        // Check if new name conflicts with existing category
        if (!category.getName().equals(dto.getName()) &&
            categoryRepository.existsByNameAndOrganizationId(dto.getName(), orgId)) {
            throw new ConflictException("Category with this name already exists");
        }

        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        category.setSortOrder(dto.getSortOrder());
        category.setIsActive(dto.getIsActive());

        if (dto.getParentCategoryId() != null) {
            Category parent = categoryRepository.findByIdAndOrganizationId(dto.getParentCategoryId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
            category.setParentCategory(parent);
        } else {
            category.setParentCategory(null);
        }

        category = categoryRepository.save(category);
        log.info("Updated category: {} for organization: {}", category.getId(), orgId);
        
        return toDTO(category);
    }

    @Transactional
    public void deleteCategory(UUID id) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        Category category = categoryRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        category.softDelete();
        categoryRepository.save(category);
        
        log.info("Deleted category: {} for organization: {}", id, orgId);
    }

    private CategoryDTO toDTO(Category category) {
        return CategoryDTO.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .parentCategoryId(category.getParentCategory() != null ? 
                        category.getParentCategory().getId() : null)
                .sortOrder(category.getSortOrder())
                .isActive(category.getIsActive())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}