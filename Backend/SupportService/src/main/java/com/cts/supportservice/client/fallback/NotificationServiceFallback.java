package com.cts.supportservice.client.fallback;

import com.cts.supportservice.client.NotificationServiceClient;
import com.cts.supportservice.dto.request.NotificationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationServiceFallback implements NotificationServiceClient {

    @Override
    public void sendNotification(NotificationRequest request) {
        log.warn("NotificationService unavailable — email NOT sent to: {}",
                request != null ? request.getRecipientEmail() : "unknown");
    }
}
