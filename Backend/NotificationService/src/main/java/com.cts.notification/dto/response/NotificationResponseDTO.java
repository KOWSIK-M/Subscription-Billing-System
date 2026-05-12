package com.cts.notification.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NotificationResponseDTO {

    private Long notificationId;
    private String status;
    private String message;
}