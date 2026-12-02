package com.app.dto.request;

import com.app.entity.SlotType;

public record SlotUpdateRequest(
        SlotType type,
        Boolean active
) {}
