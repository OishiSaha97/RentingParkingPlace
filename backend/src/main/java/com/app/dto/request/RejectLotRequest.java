package com.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectLotRequest(
        @NotBlank(message = "Reject reason is required")
        @Size(max = 500, message = "Reject reason must be at most 500 characters")
        String reason
) {}
