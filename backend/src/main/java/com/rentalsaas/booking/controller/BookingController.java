package com.rentalsaas.booking.controller;

import com.rentalsaas.booking.dto.BookingDTO;
import com.rentalsaas.booking.dto.CreateBookingRequest;
import com.rentalsaas.booking.service.BookingService;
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
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Booking management endpoints")
public class BookingController {

    private final BookingService bookingService;

    @GetMapping
    @Operation(summary = "Get all bookings")
    public ResponseEntity<ApiResponse<Page<BookingDTO>>> getAllBookings(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<BookingDTO> bookings = bookingService.getAllBookings(pageable);
        return ResponseEntity.ok(ApiResponse.success(bookings));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get booking by ID")
    public ResponseEntity<ApiResponse<BookingDTO>> getBookingById(@PathVariable UUID id) {
        BookingDTO booking = bookingService.getBookingById(id);
        return ResponseEntity.ok(ApiResponse.success(booking));
    }

    @PostMapping
    @Operation(summary = "Create new booking", 
               description = "Create a new booking with automatic availability validation and pessimistic locking to prevent double-booking")
    public ResponseEntity<ApiResponse<BookingDTO>> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        BookingDTO created = bookingService.createBooking(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Booking created successfully"));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm booking")
    public ResponseEntity<ApiResponse<BookingDTO>> confirmBooking(@PathVariable UUID id) {
        BookingDTO confirmed = bookingService.confirmBooking(id);
        return ResponseEntity.ok(ApiResponse.success(confirmed, "Booking confirmed"));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel booking")
    public ResponseEntity<ApiResponse<BookingDTO>> cancelBooking(
            @PathVariable UUID id,
            @RequestParam(required = false) String reason) {
        BookingDTO canceled = bookingService.cancelBooking(id, reason);
        return ResponseEntity.ok(ApiResponse.success(canceled, "Booking canceled"));
    }
}
