package com.rentalsaas.reports.controller;

import com.rentalsaas.common.dto.ApiResponse;
import com.rentalsaas.reports.dto.BookingTrendDTO;
import com.rentalsaas.reports.dto.DashboardStatsDTO;
import com.rentalsaas.reports.dto.InventoryUtilizationDTO;
import com.rentalsaas.reports.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Analytics and reporting endpoints")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'STAFF')")
    @Operation(summary = "Get dashboard statistics")
    public ResponseEntity<ApiResponse<DashboardStatsDTO>> getDashboardStats() {
        DashboardStatsDTO stats = reportService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping("/inventory-utilization")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @Operation(summary = "Get inventory utilization report")
    public ResponseEntity<ApiResponse<List<InventoryUtilizationDTO>>> getInventoryUtilization() {
        List<InventoryUtilizationDTO> report = reportService.getInventoryUtilization();
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/booking-trends")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @Operation(summary = "Get booking trends report")
    public ResponseEntity<ApiResponse<List<BookingTrendDTO>>> getBookingTrends(
            @RequestParam(defaultValue = "6") int months) {
        List<BookingTrendDTO> report = reportService.getBookingTrends(months);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/inventory-utilization/export")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @Operation(summary = "Export inventory utilization as CSV")
    public ResponseEntity<String> exportInventoryUtilizationCSV() {
        String csv = reportService.exportInventoryUtilizationCSV();
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "inventory-utilization.csv");
        
        return ResponseEntity.ok()
            .headers(headers)
            .body(csv);
    }

    @GetMapping("/booking-trends/export")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @Operation(summary = "Export booking trends as CSV")
    public ResponseEntity<String> exportBookingTrendsCSV(
            @RequestParam(defaultValue = "12") int months) {
        String csv = reportService.exportBookingTrendsCSV(months);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "booking-trends.csv");
        
        return ResponseEntity.ok()
            .headers(headers)
            .body(csv);
    }
}
