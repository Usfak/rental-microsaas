package com.rentalsaas.inventory.dto;

import com.rentalsaas.inventory.entity.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryTransactionDTO {
    private UUID id;
    private UUID itemId;
    private String itemName;
    private String itemSku;
    private TransactionType transactionType;
    private Integer quantity;
    private Integer previousQuantity;
    private Integer newQuantity;
    private String reason;
    private String referenceType;
    private UUID referenceId;
    private LocalDateTime createdAt;
    private String createdByName;
}