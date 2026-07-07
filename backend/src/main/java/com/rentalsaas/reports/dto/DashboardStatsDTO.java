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
public class DashboardStatsDTO {
    private Long totalBookings;
    private Long activeBookings;
    private Long totalItems;
    private Long activeItems;
    private BigDecimal totalRevenue;
    private BigDecimal monthlyRevenue;
    private Long totalCustomers;
    private Long quotesThisMonth;
}
