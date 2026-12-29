package com.cravepulse.auth;

import com.cravepulse.common.ApiException;
import com.cravepulse.common.InMemoryRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final InMemoryRateLimiter rateLimiter;
    private final String frontendUrl;
    private final String mailUsername;
    private JavaMailSender mailSender;

    public AuthService(
            UserRepository userRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            InMemoryRateLimiter rateLimiter,
            @Value("${app.frontend-url}") String frontendUrl,
            @Value("${spring.mail.username:}") String mailUsername) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimiter = rateLimiter;
        this.frontendUrl = frontendUrl;
        this.mailUsername = mailUsername;
    }

    @Autowired(required = false)
    public void setMailSender(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (request.getRole() == UserRole.ADMIN) {
            throw ApiException.forbidden("Admin accounts cannot be created via public registration");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict("EMAIL_EXISTS", "An account with this email already exists");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setActive(true);

        User saved = userRepository.save(user);
        log.info("Registered new user id={} role={}", saved.getId(), saved.getRole());

        String token = jwtService.generateToken(saved);
        return new AuthDtos.AuthResponse(token, AuthDtos.UserResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request, String clientIp) {
        rateLimiter.checkLimit("login:" + clientIp, 10, 60);

        User user = userRepository.findByEmailIgnoreCase(request.getEmail().trim())
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        if (!user.isActive()) {
            throw ApiException.forbidden("Your account has been blocked. Contact support.");
        }

        log.info("User logged in id={} role={}", user.getId(), user.getRole());
        String token = jwtService.generateToken(user);
        return new AuthDtos.AuthResponse(token, AuthDtos.UserResponse.from(user));
    }

    @Transactional
    public void forgotPassword(AuthDtos.ForgotPasswordRequest request, String clientIp) {
        rateLimiter.checkLimit("forgot:" + clientIp, 5, 300);

        userRepository.findByEmailIgnoreCase(request.getEmail().trim()).ifPresent(user -> {
            byte[] bytes = new byte[32];
            SECURE_RANDOM.nextBytes(bytes);
            String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUser(user);
            resetToken.setTokenHash(sha256(rawToken));
            resetToken.setExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
            resetToken.setUsed(false);
            resetTokenRepository.save(resetToken);

            String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
            sendResetEmail(user.getEmail(), resetLink);
            log.info("Password reset token generated for userId={}", user.getId());
        });
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        String tokenHash = sha256(request.getToken());
        PasswordResetToken resetToken = resetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> ApiException.badRequest("INVALID_TOKEN", "Invalid or expired reset token"));

        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("EXPIRED_TOKEN", "Reset token has expired or already been used");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);
        log.info("Password reset completed for userId={}", user.getId());
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return AuthDtos.UserResponse.from(user);
    }

    private void sendResetEmail(String toEmail, String resetLink) {
        if (mailSender != null && mailUsername != null && !mailUsername.isBlank()
                && !mailUsername.endsWith(".local")) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(toEmail);
                msg.setSubject("CravePulse — Password Reset Request");
                msg.setText("Reset your password within 15 minutes using this link:\n" + resetLink);
                mailSender.send(msg);
                return;
            } catch (Exception ex) {
                log.warn("Failed to send reset email via SMTP: {}", ex.getMessage());
            }
        }
        // In local dev without SMTP credentials, do not log the token itself; log only that dispatch was skipped
        log.info("SMTP not configured for live mail; password reset link generated for {}", toEmail);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
