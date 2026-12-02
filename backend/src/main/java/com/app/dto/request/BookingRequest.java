package com.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record BookingRequest(
        @Schema(example = "1")
        @NotNull(message = "Lot ID is required")
        Long lotId,

        @Schema(example = "2026-12-02T10:00:00Z")
        @NotNull(message = "Start time is required")
        Instant startTime,

        @Schema(example = "2026-12-02T12:15:00Z")
        @NotNull(message = "End time is required")
        Instant endTime,

        @Schema(example = "B-AB-123")
        @NotBlank(message = "Vehicle plate is required")
        @Size(min = 2, max = 20, message = "Vehicle plate must be between 2 and 20 characters")
        @Pattern(
                regexp = "^[A-Za-z0-9\\- ]{2,20}$",
                message = "Vehicle plate may only contain letters, digits, spaces, and hyphens"
        )
        String vehiclePlate
) {}
