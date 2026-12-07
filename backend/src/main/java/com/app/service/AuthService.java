package com.app.service;

import com.app.config.AppProperties;
import com.app.config.SecurityQuestionConstants;
import com.app.dto.request.*;
import com.app.dto.response.*;
import com.app.entity.*;
import com.app.exception.*;
import com.app.repository.PasswordResetTokenRepository;
import com.app.repository.RefreshTokenRepository;
import com.app.repository.UserRepository;
import com.app.repository.UserSecurityQuestionRepository;
import com.app.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MIN_SECURITY_QUESTIONS = 3;
    private static final int MAX_SECURITY_QUESTIONS = 5;
    private static final int MAX_RESET_FAILURES = 5;
    private static final long RESET_FAILURE_WINDOW_MINUTES = 5;
    private static final long RESET_LOCK_HOURS = 1;
    private static final long RESET_TOKEN_MINUTES = 15;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserSecurityQuestionRepository securityQuestionRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties appProperties;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new BadRequestException("Cannot register with ADMIN role");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email already exists");
        }

        List<SecurityQuestionInput> questions = request.securityQuestions();
        if (questions != null) {
            if (questions.size() < MIN_SECURITY_QUESTIONS || questions.size() > MAX_SECURITY_QUESTIONS) {
                throw new BadRequestException("Please select between 3 and 5 security questions");
            }
            Set<String> uniqueQuestions = new HashSet<>();
            for (SecurityQuestionInput q : questions) {
                String normalizedQ = q.questionText().trim().toLowerCase(Locale.ROOT);
                if (!uniqueQuestions.add(normalizedQ)) {
                    throw new BadRequestException("Security questions must be unique");
                }
            }
        }

        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .phone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .enabled(true)
                .build();

        user = userRepository.save(user);

        if (questions != null && !questions.isEmpty()) {
            User savedUser = user;
            List<UserSecurityQuestion> entities = questions.stream()
                    .map(q -> UserSecurityQuestion.builder()
                            .user(savedUser)
                            .questionText(q.questionText().trim())
                            .answerHash(passwordEncoder.encode(normalizeAnswer(q.answer())))
                            .build())
                    .toList();
            securityQuestionRepository.saveAll(entities);
        }

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }

        return issueTokens(user);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(RefreshRequest request) {
        String tokenHash = sha256(request.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (existing.isRevoked()) {
            refreshTokenRepository.revokeAllByUserId(existing.getUser().getId());
            throw new UnauthorizedException("Refresh token has already been used");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token expired");
        }

        User user = existing.getUser();
        if (!user.isEnabled()) {
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw new UnauthorizedException("Account is disabled");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokens(user);
    }

    @Transactional
    public void logout(RefreshRequest request) {
        String tokenHash = sha256(request.refreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        return toUserResponse(user);
    }

    public List<String> getPresetSecurityQuestions() {
        return SecurityQuestionConstants.PRESET_QUESTIONS;
    }

    @Transactional(readOnly = true)
    public List<SecurityQuestionPrompt> getSecurityQuestionsForReset(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new NotFoundException("Account not found"));

        checkNotLocked(user);

        List<UserSecurityQuestion> questions = new ArrayList<>(securityQuestionRepository.findByUserId(user.getId()));
        if (questions.isEmpty()) {
            throw new BadRequestException("No security questions configured for this account");
        }
        Collections.shuffle(questions);
        return questions.stream()
                .map(q -> new SecurityQuestionPrompt(q.getId(), q.getQuestionText()))
                .toList();
    }

    @Transactional(noRollbackFor = {UnauthorizedException.class, TooManyRequestsException.class, BadRequestException.class})
    public ResetTokenResponse verifySecurityAnswers(ForgotPasswordVerifyRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new NotFoundException("Account not found"));

        checkNotLocked(user);

        List<UserSecurityQuestion> stored = securityQuestionRepository.findByUserId(user.getId());
        if (stored.isEmpty()) {
            throw new BadRequestException("No security questions configured for this account");
        }

        Map<Long, String> submittedById = request.answers().stream()
                .collect(Collectors.toMap(
                        ForgotPasswordVerifyRequest.SecurityAnswerItem::questionId,
                        a -> normalizeAnswer(a.answer()),
                        (a, b) -> a
                ));

        boolean allMatch = submittedById.size() == stored.size();
        if (allMatch) {
            for (UserSecurityQuestion q : stored) {
                String submitted = submittedById.get(q.getId());
                if (submitted == null || !passwordEncoder.matches(submitted, q.getAnswerHash())) {
                    allMatch = false;
                    break;
                }
            }
        }

        Instant now = Instant.now();
        if (!allMatch) {
            if (user.getResetWindowStart() == null
                    || user.getResetWindowStart().plus(RESET_FAILURE_WINDOW_MINUTES, ChronoUnit.MINUTES).isBefore(now)) {
                user.setResetWindowStart(now);
                user.setResetFailedAttempts(1);
            } else {
                user.setResetFailedAttempts(user.getResetFailedAttempts() + 1);
            }

            if (user.getResetFailedAttempts() >= MAX_RESET_FAILURES) {
                user.setResetLockedUntil(now.plus(RESET_LOCK_HOURS, ChronoUnit.HOURS));
                userRepository.save(user);
                throw new TooManyRequestsException("Too many incorrect answers. Password reset locked for 1 hour.");
            }
            userRepository.save(user);
            int remaining = MAX_RESET_FAILURES - user.getResetFailedAttempts();
            throw new UnauthorizedException("Incorrect security answers. " + remaining + " attempt(s) remaining.");
        }

        user.setResetFailedAttempts(0);
        user.setResetWindowStart(null);
        user.setResetLockedUntil(null);
        userRepository.save(user);

        String rawToken = UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .tokenHash(sha256(rawToken))
                .expiresAt(now.plus(RESET_TOKEN_MINUTES, ChronoUnit.MINUTES))
                .used(false)
                .build();
        passwordResetTokenRepository.save(resetToken);

        return new ResetTokenResponse(rawToken);
    }

    @Transactional
    public void resetPassword(ForgotPasswordResetRequest request) {
        String tokenHash = sha256(request.resetToken().trim());
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired reset token"));

        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Invalid or expired reset token");
        }

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        token.setUsed(true);
        passwordResetTokenRepository.save(token);

        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private void checkNotLocked(User user) {
        if (user.getResetLockedUntil() != null && user.getResetLockedUntil().isAfter(Instant.now())) {
            throw new TooManyRequestsException("Too many failed attempts. Please try again after 1 hour.");
        }
    }

    private String normalizeAnswer(String answer) {
        return answer == null ? "" : answer.trim().toLowerCase(Locale.ROOT);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = UUID.randomUUID() + "-" + UUID.randomUUID();
        String tokenHash = sha256(rawRefreshToken);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(appProperties.getJwt().getRefreshDays(), ChronoUnit.DAYS))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(accessToken, rawRefreshToken, toUserResponse(user));
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }

    public static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
