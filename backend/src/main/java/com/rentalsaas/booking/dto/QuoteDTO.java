package com.rentalsaas.booking.dto;

import com.rentalsaas.booking.entity.QuoteStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuoteDTO {
    private UUID id;
    private String quoteNumber;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String eventName;
    private LocalDate eventDate;
    private LocalDate deliveryDate;
    private LocalDate pickupDate;
    private QuoteStatus status;
    private BigDecimal totalAmount;
    private LocalDate validUntil;
    private UUID convertedToBookingId;
    private String notes;
    private List<QuoteItemDTO> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdByName;
}