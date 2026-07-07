package com.rentalsaas.reports.service;

import com.rentalsaas.booking.entity.BookingStatus;
import com.rentalsaas.booking.repository.BookingRepository;
import com.rentalsaas.booking.repository.QuoteRepository;
import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.repository.ItemRepository;
import com.rentalsaas.reports.dto.BookingTrendDTO;
import com.rentalsaas.reports.dto.DashboardStatsDTO;
import com.rentalsaas.reports.dto.InventoryUtilizationDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final BookingRepository bookingRepository;
    private final QuoteRepository quoteRepository;
    private final ItemRepository itemRepository;
    private final JdbcTemplate jdbcTemplate;
    private final SecurityUtil securityUtil;

    @Transactional(readOnly = true)
    public DashboardStatsDTO getDashboardStats() {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        
        Long totalBookings = bookingRepository.countByOrganizationId(orgId);
        Long activeBookings = bookingRepository.countByOrganizationIdAndStatusIn(
            orgId, 
            List.of(BookingStatus.CONFIRMED, BookingStatus.IN_PREPARATION, 
                   BookingStatus.OUT_FOR_DELIVERY, BookingStatus.DELIVERED, BookingStatus.IN_USE)
        );
        
        Long totalItems = itemRepository.countByOrganizationId(orgId);
        Long activeItems = itemRepository.countByOrganizationIdAndIsActive(orgId, true);
        
        BigDecimal totalRevenue = bookingRepository.sumTotalAmountByOrganizationId(orgId);
        if (totalRevenue == null) totalRevenue = BigDecimal.ZERO;
        
        BigDecimal monthlyRevenue = bookingRepository.sumTotalAmountByOrganizationIdAndCreatedAtAfter(
            orgId, startOfMonth
        );
        if (monthlyRevenue == null) monthlyRevenue = BigDecimal.ZERO;
        
        Long totalCustomers = bookingRepository.countDistinctCustomersByOrganizationId(orgId);
        Long quotesThisMonth = quoteRepository.countByOrganizationIdAndCreatedAtAfter(orgId, startOfMonth);
        
        return DashboardStatsDTO.builder()
            .totalBookings(totalBookings)
            .activeBookings(activeBookings)
            .totalItems(totalItems)
            .activeItems(activeItems)
            .totalRevenue(totalRevenue)
            .monthlyRevenue(monthlyRevenue)
            .totalCustomers(totalCustomers)
            .quotesThisMonth(quotesThisMonth)
            .build();
    }

    @Transactional(readOnly = true)
    public List<InventoryUtilizationDTO> getInventoryUtilization() {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        
        String sql = """
            SELECT 
                i.id as item_id,
                i.name as item_name,
                i.sku,
                i.total_quantity,
                COUNT(DISTINCT b.id) as times_booked,
                COALESCE(SUM(bi.total_price), 0) as total_revenue
            FROM inventory_items i
            LEFT JOIN booking_items bi ON bi.item_id = i.id
            LEFT JOIN bookings b ON b.id = bi.booking_id AND b.deleted_at IS NULL
            WHERE i.organization_id = ? AND i.deleted_at IS NULL
            GROUP BY i.id, i.name, i.sku, i.total_quantity
            ORDER BY times_booked DESC
            """;
        
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            int timesBooked = rs.getInt("times_booked");
            int totalQuantity = rs.getInt("total_quantity");
            BigDecimal utilizationRate = totalQuantity > 0 
                ? BigDecimal.valueOf(timesBooked).multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalQuantity), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
            
            return InventoryUtilizationDTO.builder()
                .itemId(rs.getString("item_id"))
                .itemName(rs.getString("item_name"))
                .sku(rs.getString("sku"))
                .totalQuantity(totalQuantity)
                .timesBooked(timesBooked)
                .utilizationRate(utilizationRate)
                .totalRevenue(rs.getBigDecimal("total_revenue"))
                .build();
        }, orgId.toString());
    }

    @Transactional(readOnly = true)
    public List<BookingTrendDTO> getBookingTrends(int months) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        LocalDateTime startDate = LocalDateTime.now().minusMonths(months);
        
        String sql = """
            SELECT 
                TO_CHAR(b.created_at, 'YYYY-MM') as period,
                COUNT(*) as booking_count,
                COALESCE(SUM(b.total_amount), 0) as total_revenue
            FROM bookings b
            WHERE b.organization_id = ? 
                AND b.created_at >= ?
                AND b.deleted_at IS NULL
            GROUP BY TO_CHAR(b.created_at, 'YYYY-MM')
            ORDER BY period ASC
            """;
        
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            long bookingCount = rs.getLong("booking_count");
            BigDecimal totalRevenue = rs.getBigDecimal("total_revenue");
            BigDecimal avgValue = bookingCount > 0 
                ? totalRevenue.divide(BigDecimal.valueOf(bookingCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
            
            return BookingTrendDTO.builder()
                .period(rs.getString("period"))
                .bookingCount(bookingCount)
                .totalRevenue(totalRevenue)
                .averageBookingValue(avgValue)
                .build();
        }, orgId.toString(), startDate);
    }

    public String exportInventoryUtilizationCSV() {
        List<InventoryUtilizationDTO> data = getInventoryUtilization();
        
        StringBuilder csv = new StringBuilder();
        csv.append("Item Name,SKU,Total Quantity,Times Booked,Utilization Rate %,Total Revenue\n");
        
        for (InventoryUtilizationDTO item : data) {
            csv.append(String.format("%s,%s,%d,%d,%.2f,%.2f\n",
                escapeCsv(item.getItemName()),
                escapeCsv(item.getSku()),
                item.getTotalQuantity(),
                item.getTimesBooked(),
                item.getUtilizationRate(),
                item.getTotalRevenue()
            ));
        }
        
        return csv.toString();
    }

    public String exportBookingTrendsCSV(int months) {
        List<BookingTrendDTO> data = getBookingTrends(months);
        
        StringBuilder csv = new StringBuilder();
        csv.append("Period,Booking Count,Total Revenue,Average Booking Value\n");
        
        for (BookingTrendDTO trend : data) {
            csv.append(String.format("%s,%d,%.2f,%.2f\n",
                trend.getPeriod(),
                trend.getBookingCount(),
                trend.getTotalRevenue(),
                trend.getAverageBookingValue()
            ));
        }
        
        return csv.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
