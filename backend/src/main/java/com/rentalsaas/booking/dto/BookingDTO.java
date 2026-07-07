package com.rentalsaas.booking.dto;

import com.rentalsaas.booking.entity.BookingStatus;
import com.rentalsaas.booking.entity.PaymentStatus;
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
public class BookingDTO {
    private UUID id;
    private String bookingNumber;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String eventName;
    private String eventType;
    private LocalDate deliveryDate;
    private LocalDate eventDate;
    private LocalDate pickupDate;
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPostalCode;
    private BookingStatus status;
    private BigDecimal totalAmount;
    private BigDecimal depositAmount;
    private BigDecimal balanceAmount;
    private PaymentStatus paymentStatus;
    private String notes;
    private String internalNotes;
    private List<BookingItemDTO> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdByName;
}