package com.cts.authservice.service;

import com.cts.authservice.client.NotificationServiceClient;
import com.cts.authservice.dto.request.*;
import com.cts.authservice.dto.response.ApiResponse;
import com.cts.authservice.model.PasswordResetOTP;
import com.cts.authservice.model.Users;
import com.cts.authservice.repository.PasswordResetOTPRepository;
import com.cts.authservice.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetOTPRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationServiceClient notificationServiceClient;

    private static final long OTP_EXPIRY_MS = 900000; // 15 minutes
    private static final int MAX_OTP_ATTEMPTS = 5;

    @Transactional
    public ResponseEntity<ApiResponse> forgotPassword(ForgotPasswordRequest request) {
        log.info("Forgot password (legacy endpoint) mapped to OTP flow for email: {}", request.getEmail());
        return forgotPasswordOtp(request);
    }

    @Transactional
    public ResponseEntity<ApiResponse> resetPasswordWithToken(ResetPasswordRequest request) {
        log.warn("Token-based reset endpoint called; token flow is deprecated and disabled.");
        return ResponseEntity.status(400)
                .body(ApiResponse.builder()
                        .message("Token-based reset is disabled. Use /auth/forgot-password, /auth/verify-otp, and /auth/reset-password.")
                        .build());
    }

    // ========== OTP-BASED PASSWORD RESET ==========

    @Transactional
    public ResponseEntity<ApiResponse> forgotPasswordOtp(ForgotPasswordRequest request) {
        log.info("Forgot password (OTP) for email: {}", request.getEmail());

        Users user = userRepository.findByEmail(request.getEmail()).orElse(null);

        if (user == null) {
            log.warn("Forgot password (OTP) — email not found: {}", request.getEmail());
            // Same response whether email exists or not (prevent user enumeration)
            return ResponseEntity.ok(
                    ApiResponse.builder()
                            .message("If the email exists, an OTP has been sent")
                            .build());
        }

        // Invalidate previous OTP for this user (only one active OTP at a time)
        otpRepository.findFirstByUserAndVerifiedFalseOrderByCreatedAtDesc(user).ifPresent(oldOtp -> {
            oldOtp.setDeleted(true);
            otpRepository.save(oldOtp);
            log.info("Previous OTP invalidated for user: {}", user.getUsername());
        });

        // Generate new OTP
        String otpCode = generateOtp();
        PasswordResetOTP otp = PasswordResetOTP.builder()
                .otp(otpCode)
                .user(user)
                .expiryDate(Instant.now().plusMillis(OTP_EXPIRY_MS))
                .attempts(0)
                .maxAttempts(MAX_OTP_ATTEMPTS)
                .verified(false)
                .build();

        otpRepository.save(otp);
        log.info("OTP generated for user: {} & OTP is: {}", user.getUsername(),otpCode);

        // Send OTP email via Notification Service
        try {
            NotificationRequest notificationRequest = NotificationRequest.builder()
                    .recipientEmail(user.getEmail())
                    .templateName("PASSWORD_RESET_OTP")
                    .placeholders(Map.of(
                            "username", user.getUsername(),
                            "firstName", user.getFirstName() != null ? user.getFirstName() : user.getUsername(),
                            "otp", otpCode,
                            "expiryMinutes", "15"
                    ))
                    .build();

            notificationServiceClient.sendNotification(notificationRequest);
            log.info("OTP email sent to: {}", user.getEmail());

        } catch (Exception e) {
            // Email failed but OTP is saved — user can retry
            log.error("Failed to send OTP email to: {} — {}", user.getEmail(), e.getMessage());
        }

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .message("If the email exists, an OTP has been sent")
                        .build());
    }

    @Transactional
    public ResponseEntity<ApiResponse> verifyOtp(VerifyOtpRequest request) {
        log.info("OTP verification for email: {}", request.getEmail());

        Users user = userRepository.findByEmail(request.getEmail()).orElse(null);

        if (user == null) {
            log.warn("OTP verification — email not found: {}", request.getEmail());
            return ResponseEntity.status(400)
                    .body(ApiResponse.builder().message("Invalid email or OTP").build());
        }

        PasswordResetOTP otp = otpRepository.findFirstByUserAndVerifiedFalseOrderByCreatedAtDesc(user).orElse(null);

        if (otp == null) {
            log.warn("OTP verification — no unverified OTP found for user: {}", user.getUsername());
            return ResponseEntity.status(400)
                    .body(ApiResponse.builder().message("No OTP found. Request a new one").build());
        }

        if (otp.isExpired()) {
            log.warn("OTP verification — OTP expired for user: {}", user.getUsername());
            return ResponseEntity.status(400)
                    .body(ApiResponse.builder().message("OTP has expired").build());
        }

        if (otp.isMaxAttemptsExceeded()) {
            log.warn("OTP verification — max attempts exceeded for user: {}", user.getUsername());
            return ResponseEntity.status(429)
                    .body(ApiResponse.builder().message("Too many failed attempts. Request a new OTP").build());
        }

        if (!otp.getOtp().equals(request.getOtp())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.save(otp);
            log.warn("OTP verification — incorrect OTP for user: {} (attempt {})", user.getUsername(), otp.getAttempts());

            if (otp.isMaxAttemptsExceeded()) {
                return ResponseEntity.status(429)
                        .body(ApiResponse.builder().message("Maximum attempts exceeded. Request a new OTP").build());
            }

            return ResponseEntity.status(400)
                    .body(ApiResponse.builder()
                            .message("Invalid OTP. Attempts remaining: " + (MAX_OTP_ATTEMPTS - otp.getAttempts()))
                            .build());
        }

        // Mark OTP as verified
        otp.setVerified(true);
        otpRepository.save(otp);
        log.info("OTP verified successfully for user: {}", user.getUsername());

        // No confirmation email here — user will reset password next, which sends confirmation
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .message("OTP verified successfully. Proceed to reset your password.")
                        .build());
    }

    @Transactional
    public ResponseEntity<ApiResponse> resetPassword(ResetPasswordWithOtpRequest request) {
        log.info("Password reset with OTP for email: {}", request.getEmail());

        Users user = userRepository.findByEmail(request.getEmail()).orElse(null);

        if (user == null) {
            log.warn("Password reset with OTP — email not found: {}", request.getEmail());
            return ResponseEntity.status(400)
                    .body(ApiResponse.builder().message("Invalid email").build());
        }

        // Require prior verification; reset step should not force OTP re-entry.
        PasswordResetOTP verifiedOtp = otpRepository
                .findFirstByUserAndVerifiedTrueAndExpiryDateAfterOrderByCreatedAtDesc(user, Instant.now())
                .orElse(null);

        if (verifiedOtp == null) {
            log.warn("Password reset with OTP — no valid verified OTP found for user: {}", user.getUsername());
            return ResponseEntity.status(400)
                    .body(ApiResponse.builder().message("OTP not verified or expired").build());
        }


        // Update password
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Mark OTP as used/deleted
        verifiedOtp.setDeleted(true);
        otpRepository.save(verifiedOtp);

        log.info("Password reset successful with OTP for user: {}", user.getUsername());

        // Send confirmation email
        try {
            NotificationRequest confirmationRequest = NotificationRequest.builder()
                    .recipientEmail(user.getEmail())
                    .templateName("PASSWORD_RESET_SUCCESS")
                    .placeholders(Map.of(
                            "username", user.getUsername(),
                            "firstName", user.getFirstName() != null ? user.getFirstName() : user.getUsername()
                    ))
                    .build();

            notificationServiceClient.sendNotification(confirmationRequest);
            log.info("Password reset confirmation email sent to: {}", user.getEmail());

        } catch (Exception e) {
            log.error("Failed to send confirmation email: {}", e.getMessage());
            // Password is already reset — email failure is not critical
        }

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .message("Password reset successful")
                        .build());
    }

    @Transactional
    public ResponseEntity<ApiResponse> resendOtp(ResendOtpRequest request) {
        log.info("Resend OTP for email: {}", request.getEmail());

        Users user = userRepository.findByEmail(request.getEmail()).orElse(null);

        if (user == null) {
            log.warn("Resend OTP — email not found: {}", request.getEmail());
            return ResponseEntity.ok(
                    ApiResponse.builder()
                            .message("If the email exists, an OTP has been sent")
                            .build());
        }

        // Invalidate previous OTP
        otpRepository.findFirstByUserAndVerifiedFalseOrderByCreatedAtDesc(user).ifPresent(oldOtp -> {
            oldOtp.setDeleted(true);
            otpRepository.save(oldOtp);
            log.info("Previous OTP invalidated for user: {}", user.getUsername());
        });

        // Generate new OTP
        String otpCode = generateOtp();
        PasswordResetOTP otp = PasswordResetOTP.builder()
                .otp(otpCode)
                .user(user)
                .expiryDate(Instant.now().plusMillis(OTP_EXPIRY_MS))
                .attempts(0)
                .maxAttempts(MAX_OTP_ATTEMPTS)
                .verified(false)
                .build();

        otpRepository.save(otp);
        log.info("OTP resent for user: {} — OTP is: {}", user.getUsername(), otpCode);

        // Send OTP email
        try {
            NotificationRequest notificationRequest = NotificationRequest.builder()
                    .recipientEmail(user.getEmail())
                    .templateName("PASSWORD_RESET_OTP")
                    .placeholders(Map.of(
                            "username", user.getUsername(),
                            "firstName", user.getFirstName() != null ? user.getFirstName() : user.getUsername(),
                            "otp", otpCode,
                            "expiryMinutes", "15"
                    ))
                    .build();

            notificationServiceClient.sendNotification(notificationRequest);
            log.info("OTP resent email sent to: {}", user.getEmail());

        } catch (Exception e) {
            log.error("Failed to send resend OTP email to: {} — {}", user.getEmail(), e.getMessage());
        }

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .message("If the email exists, an OTP has been sent")
                        .build());
    }

    // ========== HELPER METHODS ==========

    private String generateOtp() {
        Random random = new Random();
        int otpValue = 100000 + random.nextInt(900000);
        return String.valueOf(otpValue);
    }
}
