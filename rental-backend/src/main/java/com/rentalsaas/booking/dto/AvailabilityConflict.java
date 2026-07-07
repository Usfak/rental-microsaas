package com.rentalsaas.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityConflict {
    private UUID bookingId;
    private String bookingNumber;
    private UUID quoteId;
    private String quoteNumber;
    private String customerName;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer lockedQuantity;
    private String status;
}