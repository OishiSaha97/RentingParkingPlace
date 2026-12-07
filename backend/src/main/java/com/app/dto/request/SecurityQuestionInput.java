package com.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SecurityQuestionInput(
        @NotBlank(message = "Security question is required")
        @Size(max = 255, message = "Security question must be at most 255 characters")
        String questionText,

        @NotBlank(message = "Security answer is required")
        @Size(max = 200, message = "Security answer must be at most 200 characters")
        String answer
) {}
