package com.cts.subscriptionservice.client.fallback;

import com.cts.subscriptionservice.client.AuthServiceClient;
import com.cts.subscriptionservice.dto.response.SubscriberResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * This class is called when:
 *   1. Auth Service is DOWN (circuit breaker is OPEN)
 *   2. Auth Service is too SLOW (timeout)
 *   3. Auth Service returns an ERROR
 *
 * Instead of crashing, we return a safe default.
 * The subscription can still be created — we just won't
 * have the billing address right now. It can be fetched later.
 */

@Slf4j
@Component
public class AuthServiceFallback implements AuthServiceClient {

    @Override
    public SubscriberResponse getSubscriber(Long userId) {
        log.warn("Auth Service unavailable — using fallback for userId: {}", userId);

        // Return a default/empty response instead of crashing
        SubscriberResponse fallback = new SubscriberResponse();
        fallback.setUserId(userId);
        fallback.setCurrency("USD");
        fallback.setTimezone("UTC");
        // billingAddress, phone, city etc. will be null
        // The service handles null gracefully
        return fallback;
    }
}