package com.app.dto.request;

import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(
        @NotNull(message = "Enabled flag is required")
        Boolean enabled
) {}
