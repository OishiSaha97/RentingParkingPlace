package com.app.dto.response;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public record LotDetailResponse(
        Long id,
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
        int totalSlots,
        int availableSlotsNow,
        List<LotImageResponse> images
) {}
