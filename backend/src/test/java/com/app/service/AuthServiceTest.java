package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.request.*;
import com.app.dto.response.AuthResponse;
import com.app.dto.response.ResetTokenResponse;
import com.app.dto.response.SecurityQuestionPrompt;
import com.app.entity.*;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.TooManyRequestsException;
import com.app.exception.UnauthorizedException;
import com.app.repository.PasswordResetTokenRepository;
import com.app.repository.RefreshTokenRepository;
import com.app.repository.UserRepository;
import com.app.repository.UserSecurityQuestionRepository;
import com.app.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserSecurityQuestionRepository securityQuestionRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getJwt().setAccessMinutes(15);
        props.getJwt().setRefreshDays(7);
        authService = new AuthService(
                userRepository, refreshTokenRepository, securityQuestionRepository,
                passwordResetTokenRepository, passwordEncoder, jwtService, props
        );
    }

    @Test
    void register_success() {
        RegisterRequest req = new RegisterRequest("Alice Driver", "Alice@Example.com", "+49123", "Secret123", Role.DRIVER);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed-pw");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-jwt");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse res = authService.register(req);

        assertThat(res.accessToken()).isEqualTo("access-jwt");
        assertThat(res.refreshToken()).isNotBlank();
        assertThat(res.user().email()).isEqualTo("alice@example.com");
        assertThat(res.user().role()).isEqualTo(Role.DRIVER);

        ArgumentCaptor<RefreshToken> rtCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(rtCaptor.capture());
        assertThat(rtCaptor.getValue().getTokenHash()).isEqualTo(AuthService.sha256(res.refreshToken()));
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest("Alice", "alice@example.com", null, "Secret123", Role.DRIVER);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_adminRole_throwsBadRequest() {
        RegisterRequest req = new RegisterRequest("Admin", "admin@example.com", null, "Secret123", Role.ADMIN);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(BadRequestException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_success() {
        User user = User.builder()
                .id(1L).fullName("Driver").email("driver@parking.test")
                .passwordHash("hash").role(Role.DRIVER).enabled(true).build();
        when(userRepository.findByEmail("driver@parking.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Driver@123", "hash")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-jwt");
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse res = authService.login(new LoginRequest("driver@parking.test", "Driver@123"));

        assertThat(res.accessToken()).isEqualTo("access-jwt");
        assertThat(res.user().email()).isEqualTo("driver@parking.test");
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        User user = User.builder()
                .id(1L).email("driver@parking.test").passwordHash("hash").role(Role.DRIVER).enabled(true).build();
        when(userRepository.findByEmail("driver@parking.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("driver@parking.test", "wrong")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void login_disabledUser_throwsUnauthorized() {
        User user = User.builder()
                .id(1L).email("driver@parking.test").passwordHash("hash").role(Role.DRIVER).enabled(false).build();
        when(userRepository.findByEmail("driver@parking.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Driver@123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("driver@parking.test", "Driver@123")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void refresh_rotatesToken() {
        User user = User.builder()
                .id(1L).email("driver@parking.test").role(Role.DRIVER).enabled(true).build();
        String oldRaw = "old-refresh-token";
        RefreshToken existing = RefreshToken.builder()
                .id(10L).userId(user.getId()).tokenHash(AuthService.sha256(oldRaw))
                .expiresAt(Instant.now().plus(5, ChronoUnit.DAYS)).revoked(false).build();

        when(refreshTokenRepository.findByTokenHash(AuthService.sha256(oldRaw))).thenReturn(Optional.of(existing));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access");
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse res = authService.refresh(new RefreshRequest(oldRaw));

        assertThat(existing.isRevoked()).isTrue();
        assertThat(res.accessToken()).isEqualTo("new-access");
        assertThat(res.refreshToken()).isNotEqualTo(oldRaw);
    }

    @Test
    void refresh_reusedRevokedToken_revokesAllUserTokensAndThrows() {
        User user = User.builder().id(7L).email("driver@parking.test").role(Role.DRIVER).enabled(true).build();
        String oldRaw = "reused-token";
        RefreshToken existing = RefreshToken.builder()
                .id(10L).userId(user.getId()).tokenHash(AuthService.sha256(oldRaw))
                .expiresAt(Instant.now().plus(5, ChronoUnit.DAYS)).revoked(true).build();

        when(refreshTokenRepository.findByTokenHash(AuthService.sha256(oldRaw))).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest(oldRaw)))
                .isInstanceOf(UnauthorizedException.class);
        verify(refreshTokenRepository).revokeAllByUserId(7L);
    }

    @Test
    void logout_revokesToken() {
        String raw = "my-refresh-token";
        RefreshToken existing = RefreshToken.builder()
                .id(10L).tokenHash(AuthService.sha256(raw)).revoked(false).build();
        when(refreshTokenRepository.findByTokenHash(AuthService.sha256(raw))).thenReturn(Optional.of(existing));

        authService.logout(new RefreshRequest(raw));

        assertThat(existing.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(existing);
    }

    @Test
    void forgotPasswordFlow_verifiesAnswersAndLocksAfter5Failures() {
        User user = User.builder().id(1L).email("alice@example.com").enabled(true).build();
        UserSecurityQuestion q1 = UserSecurityQuestion.builder().id(11L).userId(user.getId()).questionText("Q1").answerHash("h1").build();
        UserSecurityQuestion q2 = UserSecurityQuestion.builder().id(12L).userId(user.getId()).questionText("Q2").answerHash("h2").build();
        UserSecurityQuestion q3 = UserSecurityQuestion.builder().id(13L).userId(user.getId()).questionText("Q3").answerHash("h3").build();

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(securityQuestionRepository.findByUserId(1L)).thenReturn(List.of(q1, q2, q3));

        List<SecurityQuestionPrompt> prompts = authService.getSecurityQuestionsForReset("alice@example.com");
        assertThat(prompts).hasSize(3);

        // Wrong answers 5 times -> locks for 1 hour
        when(passwordEncoder.matches(any(), any())).thenReturn(false);
        ForgotPasswordVerifyRequest wrongReq = new ForgotPasswordVerifyRequest("alice@example.com", List.of(
                new ForgotPasswordVerifyRequest.SecurityAnswerItem(11L, "wrong"),
                new ForgotPasswordVerifyRequest.SecurityAnswerItem(12L, "wrong"),
                new ForgotPasswordVerifyRequest.SecurityAnswerItem(13L, "wrong")
        ));

        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> authService.verifySecurityAnswers(wrongReq))
                    .isInstanceOf(UnauthorizedException.class);
        }
        assertThatThrownBy(() -> authService.verifySecurityAnswers(wrongReq))
                .isInstanceOf(TooManyRequestsException.class);
        assertThat(user.getResetLockedUntil()).isNotNull();

        // Clear lock and verify correct answers issue token and reset password
        user.setResetLockedUntil(null);
        when(passwordEncoder.matches("ans1", "h1")).thenReturn(true);
        when(passwordEncoder.matches("ans2", "h2")).thenReturn(true);
        when(passwordEncoder.matches("ans3", "h3")).thenReturn(true);
        when(passwordResetTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ResetTokenResponse tokenRes = authService.verifySecurityAnswers(new ForgotPasswordVerifyRequest("alice@example.com", List.of(
                new ForgotPasswordVerifyRequest.SecurityAnswerItem(11L, " Ans1 "),
                new ForgotPasswordVerifyRequest.SecurityAnswerItem(12L, "ans2"),
                new ForgotPasswordVerifyRequest.SecurityAnswerItem(13L, "ans3")
        )));
        assertThat(tokenRes.resetToken()).isNotBlank();

        PasswordResetToken storedToken = PasswordResetToken.builder()
                .userId(user.getId()).tokenHash(AuthService.sha256(tokenRes.resetToken()))
                .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES)).used(false).build();
        when(passwordResetTokenRepository.findByTokenHash(AuthService.sha256(tokenRes.resetToken())))
                .thenReturn(Optional.of(storedToken));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("NewSecret123")).thenReturn("new-hash");

        authService.resetPassword(new ForgotPasswordResetRequest(tokenRes.resetToken(), "NewSecret123"));
        assertThat(storedToken.isUsed()).isTrue();
        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(refreshTokenRepository).revokeAllByUserId(1L);
    }
}
