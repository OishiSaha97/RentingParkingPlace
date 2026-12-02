package com.app.dto.response;

import java.math.BigDecimal;

public record LotSearchItemResponse(
        Long id,
        String name,
        String address,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal pricePerHour,
        boolean covered,
        boolean evCharging,
        boolean open24h,
        double distanceKm,
        int totalSlots,
        int availableSlotsNow,
        String mainImageUrl
) {}
