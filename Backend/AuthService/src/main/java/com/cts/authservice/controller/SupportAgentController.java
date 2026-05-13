package com.cts.authservice.controller;

import com.cts.authservice.dto.request.ChangePasswordRequest;
import com.cts.authservice.dto.response.ApiResponse;
import com.cts.authservice.dto.response.UserResponse;
import com.cts.authservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/**
 * Dedicated controller for support-agent self-service operations.
 *
 * Base path: /auth/support-agent
 * The API Gateway routes /auth/** → AuthService, so no new gateway route is needed.
 *
 * All endpoints here require the SUPPORT role.
 * Admin-level operations (create / list / deactivate agents) remain in UserController.
 */
@Slf4j
@RestController
@RequestMapping("/auth/support-agent")
@RequiredArgsConstructor
public class SupportAgentController {

    private final UserService userService;

    /**
     * GET /auth/support-agent/profile
     * Returns the logged-in support agent's own profile.
     */
    @GetMapping("/profile")
    @PreAuthorize("hasRole('SUPPORT')")
    public ResponseEntity<UserResponse> getMyProfile(Principal principal) {
        log.info("GET /auth/support-agent/profile — agent: {}", principal.getName());
        return userService.getMyProfile(principal.getName());
    }

    /**
     * PUT /auth/support-agent/profile
     * Support agent updates their own display name.
     */
    @PutMapping("/profile")
    @PreAuthorize("hasRole('SUPPORT')")
    public ResponseEntity<UserResponse> updateMyProfile(
            Principal principal,
            @Valid @RequestBody com.cts.authservice.dto.request.UpdateUserRequest request) {
        log.info("PUT /auth/support-agent/profile — agent: {}", principal.getName());
        return userService.updateMyProfile(principal.getName(), request);
    }

    /**
     * POST /auth/support-agent/change-password
     * Support agent changes their own password.
     */
    @PostMapping("/change-password")
    @PreAuthorize("hasRole('SUPPORT')")
    public ResponseEntity<ApiResponse> changePassword(
            Principal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        log.info("POST /auth/support-agent/change-password — agent: {}", principal.getName());
        return userService.changePassword(principal.getName(), request);
    }
}
