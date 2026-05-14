package com.cts.billingservice.client.fallback;

import com.cts.billingservice.client.AuthServiceClient;
import com.cts.billingservice.dto.response.SubscriberResponse;
import com.cts.billingservice.dto.response.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AuthServiceFallback implements AuthServiceClient {

    @Override
    public SubscriberResponse getSubscriber(Long userId) {
        log.warn("Auth Service unavailable — fallback for userId: {}", userId);
        SubscriberResponse fallback = new SubscriberResponse();
        fallback.setUserId(userId);
        fallback.setCurrency("USD");
        return fallback;
    }

    @Override
    public UserResponse getUserById(Long userId) {
        log.warn("Auth Service unavailable — getUserById fallback for userId: {}", userId);
        return null;
    }
}