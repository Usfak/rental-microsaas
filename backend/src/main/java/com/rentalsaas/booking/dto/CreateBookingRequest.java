package com.rentalsaas.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateBookingRequest {
    
    @NotBlank(message = "Customer name is required")
    private String customerName;
    
    @Email(message = "Invalid email format")
    private String customerEmail;
    
    private String customerPhone;
    private String eventName;
    private String eventType;
    
    @NotNull(message = "Delivery date is required")
    private LocalDate deliveryDate;
    
    @NotNull(message = "Event date is required")
    private LocalDate eventDate;
    
    @NotNull(message = "Pickup date is required")
    private LocalDate pickupDate;
    
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPostalCode;
    
    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<ItemQuantityRequest> items;
    
    private BigDecimal totalAmount;
    private BigDecimal depositAmount;
    private String notes;
    private String internalNotes;
}