package com.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalTime;

public record LotRequest(
        @Schema(example = "Alexanderplatz Garage")
        @NotBlank(message = "Name is required")
        @Size(max = 150, message = "Name must be at most 150 characters")
        String name,

        @Schema(example = "Central underground parking near Alexanderplatz")
        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        @Schema(example = "Alexanderstrasse 10")
        @NotBlank(message = "Address is required")
        @Size(max = 255, message = "Address must be at most 255 characters")
        String address,

        @Schema(example = "Berlin")
        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @Schema(example = "52.521918")
        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
        @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
        BigDecimal latitude,

        @Schema(example = "13.413215")
        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
        @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
        BigDecimal longitude,

        @Schema(example = "2.50")
        @NotNull(message = "Price per hour is required")
        @DecimalMin(value = "0.01", message = "Price per hour must be greater than 0")
        @Digits(integer = 6, fraction = 2, message = "Price must have at most 2 decimal places")
        BigDecimal pricePerHour,

        @Schema(example = "10")
        @Min(value = 1, message = "Total slots must be at least 1")
        @Max(value = 200, message = "Total slots must be at most 200")
        Integer totalSlots,

        @Schema(example = "08:00")
        LocalTime openingTime,

        @Schema(example = "22:00")
        LocalTime closingTime,

        @Schema(example = "false")
        boolean open24h,

        @Schema(example = "true")
        boolean covered,

        @Schema(example = "true")
        boolean evCharging,

        @Schema(example = "Europe/Berlin")
        @Size(max = 64, message = "Timezone must be at most 64 characters")
        String timezone
) {}
