package com.app.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ForgotPasswordVerifyRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        String email,

        @NotEmpty(message = "Security answers are required")
        @Valid
        List<SecurityAnswerItem> answers
) {
    public record SecurityAnswerItem(
            @NotNull(message = "Question ID is required")
            Long questionId,

            @NotBlank(message = "Answer is required")
            String answer
    ) {}
}
