package com.app.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CheckInRequest(
        @NotBlank(message = "Booking code is required")
        String bookingCode
) {}
