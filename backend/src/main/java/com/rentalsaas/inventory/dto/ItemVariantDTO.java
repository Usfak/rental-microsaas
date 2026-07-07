package com.rentalsaas.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemVariantDTO {
    private UUID id;
    private String variantName;
    private String variantType;
    private String sku;
    private Integer quantity;
    private BigDecimal priceAdjustment;
}