package com.cts.notification.client.fallback;

import com.cts.notification.client.AuthServiceClient;
import com.cts.notification.dto.response.SubscriberResponse;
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
        // Email will be null — notification will be skipped or queued
        return fallback;
    }
}

