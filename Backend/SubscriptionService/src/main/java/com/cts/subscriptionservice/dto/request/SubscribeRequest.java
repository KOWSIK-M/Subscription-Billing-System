package com.cts.subscriptionservice.dto.request;

import lombok.Data;

@Data
public class SubscribeRequest {
    private long planId;
    /**
     * How to handle an existing active plan:
     * "IMMEDIATE" - cancel current plan and activate new one now
     * "AFTER_EXPIRY" - keep current plan active; new plan starts after it expires
     */
    private String activationMode; // "IMMEDIATE" | "AFTER_EXPIRY"
}
