package com.cts.supportservice.dto.request;

import lombok.*;
import java.util.Map;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class NotificationRequest {
    private String recipientEmail;
    private String templateName;
    private Map<String, String> placeholders;
}
