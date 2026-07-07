package com.rentalsaas.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
public class CreateQuoteRequest {
    
    @NotBlank(message = "Customer name is required")
    private String customerName;
    
    @Email(message = "Invalid email format")
    private String customerEmail;
    
    private String customerPhone;
    private String eventName;
    private LocalDate eventDate;
    private LocalDate deliveryDate;
    private LocalDate pickupDate;
    
    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<ItemQuantityRequest> items;
    
    private BigDecimal totalAmount;
    private LocalDate validUntil;
    private String notes;
}