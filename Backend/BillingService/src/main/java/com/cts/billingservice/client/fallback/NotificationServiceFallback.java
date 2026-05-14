package com.cts.billingservice.client.fallback;

import com.cts.billingservice.client.NotificationServiceClient;
import com.cts.billingservice.dto.request.NotificationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationServiceFallback implements NotificationServiceClient {

    @Override
    public void sendNotification(NotificationRequest request) {
        log.warn("NotificationService unavailable — {} notification dropped for {}",
                request.getTemplateName(), request.getRecipientEmail());
    }
}
