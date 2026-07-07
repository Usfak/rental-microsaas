package com.rentalsaas.inventory.controller;

import com.rentalsaas.common.dto.ApiResponse;
import com.rentalsaas.inventory.dto.InventoryTransactionDTO;
import com.rentalsaas.inventory.entity.TransactionType;
import com.rentalsaas.inventory.service.InventoryTransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory/transactions")
@RequiredArgsConstructor
@Tag(name = "Inventory Transactions", description = "Inventory transaction history endpoints")
public class InventoryTransactionController {

    private final InventoryTransactionService transactionService;

    @GetMapping
    @Operation(summary = "Get all transactions")
    public ResponseEntity<ApiResponse<Page<InventoryTransactionDTO>>> getAllTransactions(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<InventoryTransactionDTO> transactions = transactionService.getAllTransactions(pageable);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }

    @GetMapping("/item/{itemId}")
    @Operation(summary = "Get transactions for specific item")
    public ResponseEntity<ApiResponse<Page<InventoryTransactionDTO>>> getItemTransactions(
            @PathVariable UUID itemId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<InventoryTransactionDTO> transactions = transactionService.getItemTransactions(itemId, pageable);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }

    @GetMapping("/search")
    @Operation(summary = "Search transactions")
    public ResponseEntity<ApiResponse<Page<InventoryTransactionDTO>>> searchTransactions(
            @RequestParam(required = false) UUID itemId,
            @RequestParam(required = false) TransactionType type,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<InventoryTransactionDTO> transactions = transactionService.searchTransactions(itemId, type, pageable);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }
}