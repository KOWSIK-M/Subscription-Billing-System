package com.cts.authservice.client.fallback;

import com.cts.authservice.client.NotificationServiceClient;
import com.cts.authservice.dto.request.NotificationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationServiceFallback implements NotificationServiceClient {

    @Override
    public void sendNotification(NotificationRequest request) {
        log.warn("Notification Service unavailable — email NOT sent to: {}",
                request.getRecipientEmail());
        // Password reset token is still saved in DB
        // User can retry forgot-password later
    }
}