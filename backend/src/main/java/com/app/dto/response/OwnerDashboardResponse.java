package com.app.dto.response;

import java.math.BigDecimal;

public record OwnerDashboardResponse(
        long bookingsToday,
        long activeNow,
        long upcoming,
        BigDecimal revenue,
        double occupancyLast7DaysPercent
) {}
