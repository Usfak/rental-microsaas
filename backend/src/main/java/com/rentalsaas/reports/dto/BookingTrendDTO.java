package com.rentalsaas.reports.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingTrendDTO {
    private String period; // e.g., "2026-01", "2026-02"
    private Long bookingCount;
    private BigDecimal totalRevenue;
    private BigDecimal averageBookingValue;
}
