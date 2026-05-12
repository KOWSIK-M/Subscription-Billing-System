package com.cts.subscriptionservice.controller;

import com.cts.subscriptionservice.client.AuthServiceClient;
import com.cts.subscriptionservice.dto.request.InternalSubscribeRequest;
import com.cts.subscriptionservice.dto.request.SubscribeRequest;
import com.cts.subscriptionservice.dto.response.SubscribeResponse;
import com.cts.subscriptionservice.exception.AccessDeniedException;
import com.cts.subscriptionservice.model.Subscription;
import com.cts.subscriptionservice.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("subscriptions")
@RequiredArgsConstructor
@Slf4j
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final AuthServiceClient authServiceClient;

    /**
     * GET /subscriptions/{id}
     * ADMIN can view any subscription.
     * SUBSCRIBER can only view their own.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Subscription> getSubscription(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id) {
        log.info("Fetching subscription with id={} for userId={}", id, userId);
        List<String> roleList = Arrays.asList(roles.split(","));
        Subscription subscription = subscriptionService.getSubscription(id);
        if (!roleList.contains("ADMIN") && subscription.getUserId() != userId) {
            throw new AccessDeniedException("Access denied: you can only view your own subscriptions");
        }
        return ResponseEntity.ok(subscription);
    }

    /**
     * GET /subscriptions/my
     * Subscriber views their own subscriptions.
     * userId comes from Gateway header — not from URL.
     */
    @GetMapping("/my")
    public ResponseEntity<List<Subscription>> getMySubscriptions(
            @RequestHeader("X-User-Id") Long userId
    ) {
        log.info("Fetching subscriptions for userId: {}", userId);
        return ResponseEntity.ok(subscriptionService.getSubscriptionsByUser(userId));
    }

    /**
     * GET /subscriptions/due-today
     * ADMIN only — views all subscriptions due today.
     */
    @GetMapping("/due-today")
    public ResponseEntity<List<Subscription>> getSubscriptionsDueToday(
            @RequestHeader("X-User-Roles") String roles
    ) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            throw new AccessDeniedException("Only ADMIN can view all subscriptions due today");
        }
        log.info("Fetching all subscriptions due today (admin)");
        return ResponseEntity.ok(subscriptionService.getSubscriptionsDueToday());
    }

    /**
     * PUT /subscriptions/{id}/cancel
     * SUBSCRIBER can cancel their own subscription.
     * ADMIN can cancel any subscription.
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<Subscription> cancelSubscription(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id
    ) {
        log.info("Cancel request for subscription id={} by userId={}", id, userId);
        List<String> roleList = Arrays.asList(roles.split(","));
        Subscription cancelled;
        if (roleList.contains("ADMIN")) {
            cancelled = subscriptionService.cancelSubscriptionAsAdmin(id);
        } else {
            cancelled = subscriptionService.cancelSubscription(id, userId);
        }
        return ResponseEntity.ok(cancelled);
    }

    // Internal — Billing Service fetches subscription by ID
    @GetMapping("/internal/{id}")
    public ResponseEntity<Subscription> getSubscriptionInternal(@PathVariable Long id) {
        log.info("GET /subscriptions/internal/{} — internal/feign access", id);
        return ResponseEntity.ok(subscriptionService.getSubscription(id));
    }

    // Internal — Billing Service fetches all subscriptions due today
    @GetMapping("/internal/due-today")
    public ResponseEntity<List<Subscription>> getDueTodayInternal() {
        log.info("GET /subscriptions/internal/due-today — internal/feign access");
        return ResponseEntity.ok(subscriptionService.getSubscriptionsDueToday());
    }

    /**
     * POST /subscriptions/subscribe
     * Subscribe to a plan. Handles same-plan (schedule after expiry) and
     * different-plan (immediate cancel vs schedule) scenarios.
     */
    @PostMapping("/subscribe")
    public ResponseEntity<SubscribeResponse> subscribe(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @RequestBody SubscribeRequest request) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("SUBSCRIBER") && !roleList.contains("ADMIN")) {
            throw new AccessDeniedException("Only authenticated users can subscribe to plans");
        }
        SubscribeResponse response = subscriptionService.subscribe(userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * POST /subscriptions/internal/subscribe
     * Called by BillingService (via Feign) after a successful payment.
     * No gateway headers — internal service-to-service only.
     */
    @PostMapping("/internal/subscribe")
    public ResponseEntity<SubscribeResponse> internalSubscribe(
            @RequestBody InternalSubscribeRequest request) {
        log.info("Internal subscribe: userId={}, planId={}, mode={}",
                request.getUserId(), request.getPlanId(), request.getActivationMode());
        SubscribeRequest sr = new SubscribeRequest();
        sr.setPlanId(request.getPlanId());
        sr.setActivationMode(request.getActivationMode());
        SubscribeResponse response = subscriptionService.subscribe(request.getUserId(), sr);
        return ResponseEntity.ok(response);
    }

}
