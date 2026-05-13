package com.cts.authservice.controller;

import com.cts.authservice.dto.request.ChangePasswordRequest;
import com.cts.authservice.dto.request.CreateSupportAgentRequest;
import com.cts.authservice.dto.request.UpdateUserRequest;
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
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ---- Subscriber self-service ----

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile(Principal principal) {
        log.info("GET /users/me — user: {}", principal.getName());
        return userService.getMyProfile(principal.getName());
    }

    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateMyProfile(
            Principal principal, @Valid @RequestBody UpdateUserRequest request) {
        log.info("PUT /users/me — user: {}", principal.getName());
        return userService.updateMyProfile(principal.getName(), request);
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse> changePassword(
            Principal principal, @Valid @RequestBody ChangePasswordRequest request) {
        log.info("POST /users/change-password — user: {}", principal.getName());
        return userService.changePassword(principal.getName(), request);
    }

    // ---- Support agent management (admin only) ----

    @PostMapping("/support-agents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> createSupportAgent(
            @Valid @RequestBody CreateSupportAgentRequest request) {
        log.info("POST /users/support-agents — admin creating agent: {}", request.getUsername());
        return userService.createSupportAgent(request);
    }

    @GetMapping("/support-agents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllSupportAgents() {
        log.info("GET /users/support-agents — admin listing agents");
        return userService.getAllSupportAgents();
    }

    // ---- Admin only ----

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        log.info("GET /users — admin access");
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        log.info("GET /users/{} — admin access", id);
        return userService.getUserById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        log.info("PUT /users/{} — admin access", id);
        return userService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> deleteUser(@PathVariable Long id, Principal principal) {
        log.info("DELETE /users/{} — by admin: {}", id, principal.getName());
        return userService.deleteUser(id, principal.getName());
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> deactivateUser(@PathVariable Long id) {
        log.info("POST /users/{}/deactivate", id);
        return userService.deactivateUser(id);
    }

    @PostMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> reactivateUser(@PathVariable Long id) {
        log.info("POST /users/{}/reactivate", id);
        return userService.reactivateUser(id);
    }
}