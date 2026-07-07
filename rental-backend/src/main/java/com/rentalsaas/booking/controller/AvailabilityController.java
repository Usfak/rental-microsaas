package com.rentalsaas.booking.controller;

import com.rentalsaas.booking.dto.AvailabilityRequest;
import com.rentalsaas.booking.dto.AvailabilityResponse;
import com.rentalsaas.booking.service.AvailabilityEngine;
import com.rentalsaas.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/availability")
@RequiredArgsConstructor
@Tag(name = "Availability", description = "Check inventory availability for date ranges")
public class AvailabilityController {

    private final AvailabilityEngine availabilityEngine;

    @PostMapping("/check")
    @Operation(summary = "Check item availability", 
               description = "Check if items are available for a specific date range. This is the core endpoint that prevents double-booking.")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> checkAvailability(
            @Valid @RequestBody AvailabilityRequest request) {
        
        AvailabilityResponse response = availabilityEngine.checkAvailability(request);
        
        return ResponseEntity.ok(ApiResponse.success(response, 
                response.getAvailable() ? "Items are available" : "Some items are not available"));
    }
}
