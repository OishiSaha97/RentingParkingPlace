package com.app.dto.response;

import com.app.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        Long id,
        String bookingCode,
        Long lotId,
        String lotName,
        String lotAddress,
        String lotCity,
        BigDecimal lotLatitude,
        BigDecimal lotLongitude,
        Long slotId,
        String slotNumber,
        Long userId,
        String driverName,
        String driverEmail,
        String vehiclePlate,
        Instant startTime,
        Instant endTime,
        BigDecimal totalPrice,
        BookingStatus status,
        Instant createdAt,
        Instant cancelledAt,
        Instant checkedInAt
) {}
