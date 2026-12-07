package com.app.dto.response;

import com.app.dto.request.LotRequest;
import com.app.entity.LotStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

public record LotResponse(
        Long id,
        Long ownerId,
        String ownerName,
        String name,
        String description,
        String address,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal pricePerHour,
        LocalTime openingTime,
        LocalTime closingTime,
        boolean open24h,
        boolean covered,
        boolean evCharging,
        String timezone,
        LotStatus status,
        String rejectReason,
        boolean hasPendingChanges,
        LotRequest pendingChanges,
        int totalSlots,
        int activeSlots,
        List<LotImageResponse> images,
        Instant createdAt,
        Instant updatedAt
) {}
