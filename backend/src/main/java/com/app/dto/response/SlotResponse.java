package com.app.dto.response;

import com.app.entity.SlotType;

public record SlotResponse(
        Long id,
        String slotNumber,
        SlotType type,
        boolean active
) {}
