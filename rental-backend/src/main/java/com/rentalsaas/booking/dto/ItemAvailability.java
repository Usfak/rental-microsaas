package com.rentalsaas.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemAvailability {
    private UUID itemId;
    private String itemName;
    private String itemSku;
    private UUID variantId;
    private String variantName;
    private Integer requestedQuantity;
    private Integer availableQuantity;
    private Integer totalQuantity;
    private Integer lockedQuantity;
    private Boolean isAvailable;
    
    @Builder.Default
    private List<AvailabilityConflict> conflicts = new ArrayList<>();
}