package com.cts.authservice.controller;

import com.cts.authservice.dto.request.UpdateSubscriberRequest;
import com.cts.authservice.dto.response.SubscriberResponse;
import com.cts.authservice.service.SubscriberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@Slf4j
@RestController
@RequestMapping("/subscribers")
@RequiredArgsConstructor
public class SubscriberController {

    private final SubscriberService subscriberService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('SUBSCRIBER')")
    public ResponseEntity<SubscriberResponse> getMyProfile(Principal principal) {
        log.info("GET /subscribers/me — user: {}", principal.getName());
        return subscriberService.getMyProfile(principal.getName());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('SUBSCRIBER')")
    public ResponseEntity<SubscriberResponse> updateMyProfile(
            Principal principal, @Valid @RequestBody UpdateSubscriberRequest request) {
        log.info("PUT /subscribers/me — user: {}", principal.getName());
        return subscriberService.updateMyProfile(principal.getName(), request);
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubscriberResponse> getByUserId(@PathVariable Long userId) {
        log.info("GET /subscribers/{} — admin/internal access", userId);
        return subscriberService.getByUserId(userId);
    }

    // Internal — for Feign calls from other microservices (no auth)
    @GetMapping("/internal/{userId}")
    public ResponseEntity<SubscriberResponse> getByUserIdInternal(@PathVariable Long userId) {
        log.info("GET /subscribers/internal/{} — internal/feign access", userId);
        return subscriberService.getByUserId(userId);
    }
}