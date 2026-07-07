package com.rentalsaas.reports.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryUtilizationDTO {
    private String itemId;
    private String itemName;
    private String sku;
    private Integer totalQuantity;
    private Integer timesBooked;
    private BigDecimal utilizationRate;
    private BigDecimal totalRevenue;
}
