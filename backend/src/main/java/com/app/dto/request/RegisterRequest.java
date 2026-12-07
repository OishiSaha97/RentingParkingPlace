package com.app.dto.request;

import com.app.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RegisterRequest(
        @Schema(example = "Alice Driver")
        @NotBlank(message = "Full name is required")
        @Size(max = 120, message = "Full name must be at most 120 characters")
        String fullName,

        @Schema(example = "alice@example.com")
        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        @Size(max = 180, message = "Email must be at most 180 characters")
        String email,

        @Schema(example = "+49123456789")
        @Size(max = 30, message = "Phone must be at most 30 characters")
        String phone,

        @Schema(example = "Secret123")
        @NotBlank(message = "Password is required")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$",
                message = "Password must be at least 8 characters and include uppercase, lowercase, and a digit"
        )
        String password,

        @Schema(example = "DRIVER", allowableValues = {"DRIVER", "OWNER"})
        @NotNull(message = "Role is required")
        Role role,

        @Valid
        List<SecurityQuestionInput> securityQuestions
) {
    public RegisterRequest(String fullName, String email, String phone, String password, Role role) {
        this(fullName, email, phone, password, role, null);
    }
}
