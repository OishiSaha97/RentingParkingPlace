package com.app.dto.response;

public record AvailabilityResponse(
        int totalSlots,
        int freeSlots
) {}
