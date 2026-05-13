package com.cts.authservice.service;

import com.cts.authservice.client.NotificationServiceClient;
import com.cts.authservice.dto.request.LoginRequest;
import com.cts.authservice.dto.request.NotificationRequest;
import com.cts.authservice.dto.request.RegisterRequest;
import com.cts.authservice.dto.response.AuthResponse;
import com.cts.authservice.model.RefreshToken;
import com.cts.authservice.model.Role;
import com.cts.authservice.model.Users;
import com.cts.authservice.model.enums.RoleName;
import com.cts.authservice.repository.RoleRepository;
import com.cts.authservice.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CookieService cookieService;
    private final RefreshTokenService refreshTokenService;
    private final NotificationServiceClient notificationServiceClient;

    // Register

    @Transactional
    public ResponseEntity<AuthResponse> register(RegisterRequest request) {

        log.info("Registration attempt for username: {}", request.getUsername());

        // Validate uniqueness
        if (userRepository.existsByUsername(request.getUsername())) {
            log.warn("Registration failed — username already exists: {}", request.getUsername());
            return ResponseEntity.status(409)
                    .body(AuthResponse.builder()
                            .message("Username already exists")
                            .build());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Registration failed — email already exists: {}", request.getEmail());
            return ResponseEntity.status(409)
                    .body(AuthResponse.builder()
                            .message("Email already exists")
                            .build());
        }

        // Fetch the default SUBSCRIBER role
        Role subscriberRole = roleRepository.findByName(RoleName.SUBSCRIBER)
                .orElseThrow(() -> new RuntimeException("Default role SUBSCRIBER not found. Did data.sql run?"));

        // Build and save the user
        Users user = Users.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .password(passwordEncoder.encode(request.getPassword()))
                .status("ACTIVE")
                .roles(Set.of(subscriberRole))
                .build();

        userRepository.save(user);

        log.info("User registered successfully: {}", user.getUsername());

        // Send welcome email — fire and forget so registration is never delayed
        final String regEmail     = user.getEmail();
        final String regFirstName = user.getFirstName() != null ? user.getFirstName() : user.getUsername();
        final String regUsername  = user.getUsername();
        CompletableFuture.runAsync(() -> {
            try {
                notificationServiceClient.sendNotification(NotificationRequest.builder()
                        .recipientEmail(regEmail)
                        .templateName("WELCOME")
                        .placeholders(Map.of("firstName", regFirstName, "username", regUsername))
                        .build());
            } catch (Exception e) {
                log.warn("Welcome notification failed for {}: {}", regUsername, e.getMessage());
            }
        });

        // Auto-login: generate tokens and return with cookies
        return buildAuthResponse(user, "Registration successful");
    }

    // Login

    public ResponseEntity<AuthResponse> login(LoginRequest request) {

        log.info("Login attempt for username: {}", request.getUsername());

        // Verify credentials
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        // Load user
        Users user = userRepository.findByUsername(request.getUsername())
                .orElseThrow();

        log.info("Login successful for user: {}", user.getUsername());

        // Send login alert — fire and forget so login is never delayed by email
        final String loginEmail     = user.getEmail();
        final String loginFirstName = user.getFirstName() != null ? user.getFirstName() : user.getUsername();
        final String loginUsername  = user.getUsername();
        final String loginTime      = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
        CompletableFuture.runAsync(() -> {
            try {
                notificationServiceClient.sendNotification(NotificationRequest.builder()
                        .recipientEmail(loginEmail)
                        .templateName("LOGIN_ALERT")
                        .placeholders(Map.of(
                                "firstName", loginFirstName,
                                "username",  loginUsername,
                                "loginTime", loginTime
                        ))
                        .build());
            } catch (Exception e) {
                log.warn("Login alert failed for {}: {}", loginUsername, e.getMessage());
            }
        });

        // Generate tokens, set cookies, return response
        return buildAuthResponse(user, "Login successful");
    }

    // Refresh

    @Transactional
    public ResponseEntity<AuthResponse> refresh(String refreshTokenValue) {

        log.info("Token refresh attempt");

        if (refreshTokenValue == null) {
            log.warn("Refresh failed — no refresh token in request");
            return ResponseEntity.status(401)
                    .body(AuthResponse.builder()
                            .message("Refresh token not found")
                            .build());
        }

        // Validate the refresh token
        RefreshToken oldToken = refreshTokenService.validateRefreshToken(refreshTokenValue)
                .orElse(null);

        if (oldToken == null) {
            log.warn("Refresh failed — invalid or expired refresh token");
            return ResponseEntity.status(401)
                    .body(AuthResponse.builder()
                            .message("Invalid or expired refresh token")
                            .build());
        }

        // Rotate: revoke old, create new
        RefreshToken newToken = refreshTokenService.rotateRefreshToken(oldToken);
        Users user = newToken.getUser();

        // Generate new access token
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();

        String newAccessToken = jwtService.generateAccessToken(user.getUsername(),user.getId(), roles);

        // Build cookies
        ResponseCookie accessCookie = cookieService.createAccessTokenCookie(newAccessToken);
        ResponseCookie refreshCookie = cookieService.createRefreshTokenCookie(newToken.getToken());

        log.info("Token refreshed successfully for user: {}", user.getUsername());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(AuthResponse.builder()
                        .message("Token refreshed")
                        .userId(user.getId())
                        .username(user.getUsername())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .roles(roles)
                        .build());
    }

    // Logout

    @Transactional
    public ResponseEntity<AuthResponse> logout(String username) {
        log.info("Logout attempt for user: {}", username != null ? username : "[unknown]");

        // Best-effort: revoke refresh tokens if we know who they are
        if (username != null) {
            Users user = userRepository.findByUsername(username).orElse(null);
            if (user != null) {
                refreshTokenService.revokeAllTokensForUser(user.getId());
                log.info("All refresh tokens revoked for user: {}", username);
            }
        }

        SecurityContextHolder.clearContext();

        // ALWAYS delete cookies, even if we don't know who the user is
        ResponseCookie deleteAccess = cookieService.deleteAccessTokenCookie();
        ResponseCookie deleteRefresh = cookieService.deleteRefreshTokenCookie();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, deleteAccess.toString())
                .header(HttpHeaders.SET_COOKIE, deleteRefresh.toString())
                .body(AuthResponse.builder()
                        .message("Logout successful")
                        .build());
    }

    // Helper

    private ResponseEntity<AuthResponse> buildAuthResponse(Users user, String message) {

        // Extract role names as strings
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();

        // Generate tokens
        String accessToken = jwtService.generateAccessToken(user.getUsername(),user.getId(), roles);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        // Create cookies
        ResponseCookie accessCookie = cookieService.createAccessTokenCookie(accessToken);
        ResponseCookie refreshCookie = cookieService.createRefreshTokenCookie(refreshToken.getToken());

        log.debug("Auth response built for user: {} with roles: {}", user.getUsername(), roles);

        // Build response with Set-Cookie headers
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(AuthResponse.builder()
                        .message(message)
                        .userId(user.getId())
                        .username(user.getUsername())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .roles(roles)
                        .build());
    }

}
