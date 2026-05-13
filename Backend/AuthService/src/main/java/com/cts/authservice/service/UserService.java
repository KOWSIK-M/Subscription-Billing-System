package com.cts.authservice.service;

import com.cts.authservice.dto.request.ChangePasswordRequest;
import com.cts.authservice.dto.request.CreateSupportAgentRequest;
import com.cts.authservice.dto.request.UpdateUserRequest;
import com.cts.authservice.dto.response.ApiResponse;
import com.cts.authservice.dto.response.UserResponse;
import com.cts.authservice.model.Role;
import com.cts.authservice.model.Users;
import com.cts.authservice.model.enums.RoleName;
import com.cts.authservice.repository.RoleRepository;
import com.cts.authservice.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    // ---- Support Agent management ----

    @Transactional
    public ResponseEntity<UserResponse> createSupportAgent(CreateSupportAgentRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.status(409)
                    .body(UserResponse.builder().username("Username already exists").build());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            return ResponseEntity.status(409)
                    .body(UserResponse.builder().username("Email already in use").build());
        }
        Role supportRole = roleRepository.findByName(RoleName.SUPPORT)
                .orElseThrow(() -> new RuntimeException("SUPPORT role not found. Check data.sql seeding."));
        Users user = Users.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .password(passwordEncoder.encode(request.getPassword()))
                .status("ACTIVE")
                .roles(Set.of(supportRole))
                .build();
        userRepository.save(user);
        log.info("Support agent created: {}", user.getUsername());
        return ResponseEntity.ok(mapToResponse(user));
    }

    public ResponseEntity<List<UserResponse>> getAllSupportAgents() {
        List<UserResponse> agents = userRepository.findAll().stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.SUPPORT))
                .map(this::mapToResponse)
                .toList();
        return ResponseEntity.ok(agents);
    }

    // ---- General user management ----

    public ResponseEntity<List<UserResponse>> getAllUsers() {
        log.info("Fetching all users");
        List<UserResponse> users = userRepository.findAll().stream()
                .map(this::mapToResponse).toList();
        return ResponseEntity.ok(users);
    }

    public ResponseEntity<UserResponse> getUserById(Long id) {
        log.info("Fetching user id: {}", id);
        Users user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(mapToResponse(user));
    }

    public ResponseEntity<UserResponse> getMyProfile(String username) {
        log.info("Fetching profile for: {}", username);
        Users user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(mapToResponse(user));
    }

    @Transactional
    public ResponseEntity<UserResponse> updateMyProfile(String username, UpdateUserRequest request) {
        log.info("Updating profile for: {}", username);
        Users user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        return updateUser(user.getId(), request);
    }

    @Transactional
    public ResponseEntity<UserResponse> updateUser(Long id, UpdateUserRequest request) {
        log.info("Updating user id: {}", id);
        Users user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        if (request.getUsername() != null) {
            if (userRepository.existsByUsername(request.getUsername())
                    && !user.getUsername().equals(request.getUsername())) {
                return ResponseEntity.status(409).build();
            }
            user.setUsername(request.getUsername());
        }
        if (request.getEmail() != null) {
            if (userRepository.existsByEmail(request.getEmail())
                    && !user.getEmail().equals(request.getEmail())) {
                return ResponseEntity.status(409).build();
            }
            user.setEmail(request.getEmail());
        }
        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());

        userRepository.save(user);
        log.info("User updated: {}", user.getUsername());
        return ResponseEntity.ok(mapToResponse(user));
    }

    @Transactional
    public ResponseEntity<ApiResponse> changePassword(String username, ChangePasswordRequest request) {
        log.info("Password change for: {}", username);
        Users user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            log.warn("Incorrect current password for: {}", username);
            return ResponseEntity.status(401)
                    .body(ApiResponse.builder().message("Current password is incorrect").build());
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Password changed for: {}", username);
        return ResponseEntity.ok(ApiResponse.builder().message("Password changed successfully").build());
    }

    @Transactional
    public ResponseEntity<ApiResponse> deleteUser(Long id, String deletedBy) {
        log.info("Soft delete user id: {} by: {}", id, deletedBy);
        Users user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        user.softDelete(deletedBy);
        userRepository.save(user);
        log.info("User soft-deleted: {}", user.getUsername());
        return ResponseEntity.ok(ApiResponse.builder().message("User deleted successfully").build());
    }

    @Transactional
    public ResponseEntity<ApiResponse> deactivateUser(Long id) {
        return updateStatus(id, "INACTIVE", "User deactivated");
    }

    @Transactional
    public ResponseEntity<ApiResponse> reactivateUser(Long id) {
        return updateStatus(id, "ACTIVE", "User reactivated");
    }

    private ResponseEntity<ApiResponse> updateStatus(Long id, String status, String message) {
        Users user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        user.setStatus(status);
        userRepository.save(user);
        log.info("User {} status → {}", user.getUsername(), status);
        return ResponseEntity.ok(ApiResponse.builder().message(message).build());
    }

    private UserResponse mapToResponse(Users user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .status(user.getStatus())
                .roles(user.getRoles().stream()
                        .map(r -> r.getName().name()).toList())
                .createdAt(user.getCreatedAt())
                .createdBy(user.getCreatedBy())
                .updatedAt(user.getUpdatedAt())
                .updatedBy(user.getUpdatedBy())
                .build();
    }
}

