package com.app.dto.request;

import com.app.entity.SlotType;
import jakarta.validation.constraints.NotNull;

public record SlotCreateRequest(
        @NotNull(message = "Slot type is required")
        SlotType type
) {}
