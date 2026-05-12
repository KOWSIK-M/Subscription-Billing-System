package com.cts.authservice.controller;

import com.cts.authservice.dto.request.*;
import com.cts.authservice.dto.response.AuthResponse;
import com.cts.authservice.repository.UserRepository;
import com.cts.authservice.service.AuthService;
import com.cts.authservice.service.CookieService;
import com.cts.authservice.service.JwtService;
import com.cts.authservice.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CookieService cookieService;
    private final PasswordResetService passwordResetService;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request) {
        String refreshToken = cookieService.extractRefreshToken(request);
        return authService.refresh(refreshToken);
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthResponse> logout(HttpServletRequest request) {
        // Try to identify the user from the access_token cookie (best-effort)
        String accessToken = cookieService.extractAccessToken(request);
        String username = null;

        if (accessToken != null && jwtService.isTokenValid(accessToken)) {
            username = jwtService.extractUsername(accessToken);
        }

        return authService.logout(username);  // pass username (could be null)
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me(Principal principal) {
        log.info("GET /auth/me — user: {}", principal.getName());

        // Extract roles from SecurityContext
        var authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();

        List<String> roles = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .toList();

        // Get userId from JWT token (stored in cookie)
        // We can read it from the cookie service, or just fetch from DB
        var user = userRepository.findByUsername(principal.getName()).orElse(null);
        Long userId = user != null ? user.getId() : null;

        return ResponseEntity.ok(
                AuthResponse.builder()
                        .message("Authenticated")
                        .userId(userId)
                        .username(principal.getName())
                        .roles(roles)
                        .build());
    }


    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request){
        log.info("POST /auth/forgot-password — requesting OTP for email: {}", request.getEmail());
        return passwordResetService.forgotPasswordOtp(request);
    }

//    @PostMapping("/reset-password")
//    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
//        return passwordResetService.resetPassword(request);
//    }

    // ========== OTP-BASED PASSWORD RESET ENDPOINTS ==========


    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        log.info("POST /auth/verify-otp — verifying OTP for email: {}", request.getEmail());
        return passwordResetService.verifyOtp(request);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordWithOtpRequest request) {
        log.info("POST /auth/reset-password — resetting password for email: {}", request.getEmail());
        return passwordResetService.resetPassword(request);
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        log.info("POST /auth/resend-otp — resending OTP for email: {}", request.getEmail());
        return passwordResetService.resendOtp(request);
    }
}
