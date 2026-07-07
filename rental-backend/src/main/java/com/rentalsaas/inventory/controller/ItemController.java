package com.rentalsaas.inventory.controller;

import com.rentalsaas.common.dto.ApiResponse;
import com.rentalsaas.inventory.dto.ItemDTO;
import com.rentalsaas.inventory.service.ItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory/items")
@RequiredArgsConstructor
@Tag(name = "Items", description = "Inventory item management endpoints")
public class ItemController {

    private final ItemService itemService;

    @GetMapping
    @Operation(summary = "Get all items with pagination")
    public ResponseEntity<ApiResponse<Page<ItemDTO>>> getAllItems(
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        Page<ItemDTO> items = itemService.getAllItems(pageable);
        return ResponseEntity.ok(ApiResponse.success(items));
    }

    @GetMapping("/search")
    @Operation(summary = "Search items")
    public ResponseEntity<ApiResponse<Page<ItemDTO>>> searchItems(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean isActive,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        Page<ItemDTO> items = itemService.searchItems(categoryId, search, isActive, pageable);
        return ResponseEntity.ok(ApiResponse.success(items));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get item by ID")
    public ResponseEntity<ApiResponse<ItemDTO>> getItemById(@PathVariable UUID id) {
        ItemDTO item = itemService.getItemById(id);
        return ResponseEntity.ok(ApiResponse.success(item));
    }

    @PostMapping
    @Operation(summary = "Create new item")
    public ResponseEntity<ApiResponse<ItemDTO>> createItem(@Valid @RequestBody ItemDTO dto) {
        ItemDTO created = itemService.createItem(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Item created successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update item")
    public ResponseEntity<ApiResponse<ItemDTO>> updateItem(
            @PathVariable UUID id,
            @Valid @RequestBody ItemDTO dto) {
        ItemDTO updated = itemService.updateItem(id, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "Item updated successfully"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete item")
    public ResponseEntity<ApiResponse<Void>> deleteItem(@PathVariable UUID id) {
        itemService.deleteItem(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Item deleted successfully"));
    }
}