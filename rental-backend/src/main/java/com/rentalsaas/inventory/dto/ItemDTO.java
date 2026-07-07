package com.rentalsaas.inventory.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemDTO {
    private UUID id;
    
    private UUID categoryId;
    private String categoryName;
    
    @NotBlank(message = "Item name is required")
    @Size(min = 2, max = 255, message = "Item name must be between 2 and 255 characters")
    private String name;
    
    private String description;
    
    @Size(max = 100, message = "SKU must not exceed 100 characters")
    private String sku;
    
    @NotNull(message = "Total quantity is required")
    @Min(value = 0, message = "Total quantity must be at least 0")
    private Integer totalQuantity;
    
    private Integer availableQuantity;
    private Integer damagedQuantity;
    private Integer lostQuantity;
    private Integer underRepairQuantity;
    
    @DecimalMin(value = "0.0", inclusive = true, message = "Unit price must be positive")
    private BigDecimal unitPrice;
    
    @DecimalMin(value = "0.0", inclusive = true, message = "Replacement cost must be positive")
    private BigDecimal replacementCost;
    
    private Boolean isActive;
    private String imageUrl;
    private String notes;
    
    @Builder.Default
    private List<ItemVariantDTO> variants = new ArrayList<>();
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdByName;
    private String updatedByName;
}