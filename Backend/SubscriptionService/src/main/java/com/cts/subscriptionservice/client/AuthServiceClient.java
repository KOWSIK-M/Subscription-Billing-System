package com.cts.subscriptionservice.client;

import com.cts.subscriptionservice.client.fallback.AuthServiceFallback;
import com.cts.subscriptionservice.dto.response.SubscriberResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Feign Client to call Auth Service.
 *
 * name = "AUTH-SERVICE" → Eureka lookup (no hardcoded URL)
 *
 * WHEN TO USE THIS:
 *   When the Subscription Service needs subscriber data
 *   (billing address, email, phone) from Auth Service.
 *
 * WHEN NOT TO USE THIS:
 *   For role checks — use X-User-Roles header from Gateway instead.
 *   For userId — use X-User-Id header from Gateway instead.
 */

/**
 * fallback = AuthServiceFallback.class
 *
 * When the circuit breaker is OPEN (Auth Service is down),
 * instead of throwing an exception, Feign calls the fallback
 * method which returns a safe default response.
 */

@FeignClient(name = "AUTH-SERVICE", fallback = AuthServiceFallback.class)
public interface AuthServiceClient {
    @GetMapping("/subscribers/internal/{userId}")
    SubscriberResponse getSubscriber(@PathVariable("userId") Long userId);
}
