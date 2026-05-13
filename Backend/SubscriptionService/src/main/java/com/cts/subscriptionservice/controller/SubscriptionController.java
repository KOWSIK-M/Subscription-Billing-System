package com.cts.subscriptionservice.controller;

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

    @GetMapping("/my")
    public ResponseEntity<List<Subscription>> getMySubscriptions(
            @RequestHeader("X-User-Id") Long userId
    ) {
        log.info("Fetching subscriptions for userId: {}", userId);
        return ResponseEntity.ok(subscriptionService.getSubscriptionsByUser(userId));
    }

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

    @GetMapping("/internal/{id}")
    public ResponseEntity<Subscription> getSubscriptionInternal(@PathVariable Long id) {
        log.info("GET /subscriptions/internal/{} — internal/feign access", id);
        return ResponseEntity.ok(subscriptionService.getSubscription(id));
    }

    @GetMapping("/internal/due-today")
    public ResponseEntity<List<Subscription>> getDueTodayInternal() {
        log.info("GET /subscriptions/internal/due-today — internal/feign access");
        return ResponseEntity.ok(subscriptionService.getSubscriptionsDueToday());
    }

    @PostMapping("/internal/renew/{id}")
    public ResponseEntity<Void> renewSubscription(@PathVariable Long id) {
        log.info("POST /subscriptions/internal/renew/{} — advancing nextBillingDate", id);
        subscriptionService.renewSubscription(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/subscribe")
    public ResponseEntity<SubscribeResponse> subscribe(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @RequestBody SubscribeRequest request) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("SUBSCRIBER") && !roleList.contains("ADMIN")) {
            throw new AccessDeniedException("Only authenticated users can subscribe to plans");
        }
        return ResponseEntity.ok(subscriptionService.subscribe(userId, request));
    }

    @PostMapping("/internal/subscribe")
    public ResponseEntity<SubscribeResponse> internalSubscribe(
            @RequestBody InternalSubscribeRequest request) {
        log.info("internalSubscribe: userId={}, planId={}", request.getUserId(), request.getPlanId());
        SubscribeRequest sr = new SubscribeRequest();
        sr.setPlanId(request.getPlanId());
        try {
            SubscribeResponse response = subscriptionService.subscribe(request.getUserId(), sr);
            log.info("internalSubscribe SUCCESS: userId={}, planId={}", request.getUserId(), request.getPlanId());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("internalSubscribe FAILED: userId={}, planId={}, error={}",
                    request.getUserId(), request.getPlanId(), e.getMessage(), e);
            throw e;
        }
    }
}
