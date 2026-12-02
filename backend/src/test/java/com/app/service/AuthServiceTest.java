package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.request.LoginRequest;
import com.app.dto.request.RefreshRequest;
import com.app.dto.request.RegisterRequest;
import com.app.dto.response.AuthResponse;
import com.app.entity.RefreshToken;
import com.app.entity.Role;
import com.app.entity.User;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.UnauthorizedException;
import com.app.repository.RefreshTokenRepository;
import com.app.repository.UserRepository;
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
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getJwt().setAccessMinutes(15);
        props.getJwt().setRefreshDays(7);
        authService = new AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService, props);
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
                .id(10L).user(user).tokenHash(AuthService.sha256(oldRaw))
                .expiresAt(Instant.now().plus(5, ChronoUnit.DAYS)).revoked(false).build();

        when(refreshTokenRepository.findByTokenHash(AuthService.sha256(oldRaw))).thenReturn(Optional.of(existing));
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
                .id(10L).user(user).tokenHash(AuthService.sha256(oldRaw))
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
}
