package com.app.controller;

import com.app.dto.request.*;
import com.app.dto.response.AuthResponse;
import com.app.dto.response.ResetTokenResponse;
import com.app.dto.response.SecurityQuestionPrompt;
import com.app.dto.response.UserResponse;
import com.app.exception.ApiError;
import com.app.security.UserPrincipal;
import com.app.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, token refresh, logout, and profile")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Register a new DRIVER or OWNER account")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registered successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Email already exists", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @Operation(summary = "Log in with email and password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authenticated"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials or disabled account", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @Operation(summary = "Rotate refresh token and issue a new access token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens rotated"),
            @ApiResponse(responseCode = "401", description = "Invalid, expired, or revoked refresh token", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @Operation(summary = "Revoke refresh token on logout")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Logged out"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Get current authenticated user profile")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current user details"),
            @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.me(principal.getId()));
    }

    @Operation(summary = "List the 20 preset security questions")
    @GetMapping("/security-questions")
    public ResponseEntity<List<String>> getPresetSecurityQuestions() {
        return ResponseEntity.ok(authService.getPresetSecurityQuestions());
    }

    @Operation(summary = "Get user's security questions in random order for password reset")
    @PostMapping("/forgot-password/questions")
    public ResponseEntity<List<SecurityQuestionPrompt>> getResetQuestions(
            @Valid @RequestBody ForgotPasswordEmailRequest request
    ) {
        return ResponseEntity.ok(authService.getSecurityQuestionsForReset(request.email()));
    }

    @Operation(summary = "Verify security question answers and issue a 15-minute reset token")
    @PostMapping("/forgot-password/verify")
    public ResponseEntity<ResetTokenResponse> verifyResetAnswers(
            @Valid @RequestBody ForgotPasswordVerifyRequest request
    ) {
        return ResponseEntity.ok(authService.verifySecurityAnswers(request));
    }

    @Operation(summary = "Set a new password using a one-time reset token")
    @PostMapping("/forgot-password/reset")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ForgotPasswordResetRequest request
    ) {
        authService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }
}
