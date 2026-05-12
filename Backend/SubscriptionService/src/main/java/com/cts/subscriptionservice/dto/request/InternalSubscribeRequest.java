package com.cts.subscriptionservice.dto.request;

import lombok.Data;

@Data
public class InternalSubscribeRequest {
    private Long userId;
    private long planId;
    private String activationMode;
}
