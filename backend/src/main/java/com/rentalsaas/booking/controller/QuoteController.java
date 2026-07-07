package com.rentalsaas.booking.controller;

import com.rentalsaas.booking.dto.QuoteDTO;
import com.rentalsaas.booking.entity.QuoteStatus;
import com.rentalsaas.booking.service.QuoteService;
import com.rentalsaas.common.dto.ApiResponse;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/quotes")
@RequiredArgsConstructor
@Tag(name = "Quotes", description = "Quote management endpoints")
public class QuoteController {

    private final QuoteService quoteService;

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Create a new quote")
    public ResponseEntity<ApiResponse<QuoteDTO>> createQuote(@Valid @RequestBody QuoteDTO quoteDTO) {
        QuoteDTO created = quoteService.createQuote(quoteDTO);
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(ApiResponse.success(created, "Quote created successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Get quote by ID")
    public ResponseEntity<ApiResponse<QuoteDTO>> getQuote(@PathVariable UUID id) {
        QuoteDTO quote = quoteService.getQuoteById(id);
        return ResponseEntity.ok(ApiResponse.success(quote));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Get all quotes with pagination")
    public ResponseEntity<ApiResponse<Page<QuoteDTO>>> getAllQuotes(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<QuoteDTO> quotes = quoteService.getAllQuotes(pageable);
        return ResponseEntity.ok(ApiResponse.success(quotes));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Search quotes by status")
    public ResponseEntity<ApiResponse<Page<QuoteDTO>>> searchQuotes(
            @RequestParam(required = false) QuoteStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<QuoteDTO> quotes = quoteService.searchQuotes(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(quotes));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Update a quote")
    public ResponseEntity<ApiResponse<QuoteDTO>> updateQuote(
            @PathVariable UUID id,
            @Valid @RequestBody QuoteDTO quoteDTO) {
        QuoteDTO updated = quoteService.updateQuote(id, quoteDTO);
        return ResponseEntity.ok(ApiResponse.success(updated, "Quote updated successfully"));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Update quote status")
    public ResponseEntity<ApiResponse<QuoteDTO>> updateQuoteStatus(
            @PathVariable UUID id,
            @RequestParam QuoteStatus status) {
        QuoteDTO updated = quoteService.updateQuoteStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success(updated, "Quote status updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @Operation(summary = "Delete a quote")
    public ResponseEntity<ApiResponse<Void>> deleteQuote(@PathVariable UUID id) {
        quoteService.deleteQuote(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Quote deleted successfully"));
    }

    @PostMapping("/{id}/convert")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Convert quote to booking")
    public ResponseEntity<ApiResponse<QuoteDTO>> convertToBooking(@PathVariable UUID id) {
        QuoteDTO converted = quoteService.convertToBooking(id);
        return ResponseEntity.ok(ApiResponse.success(converted, "Quote converted to booking successfully"));
    }
}
