package com.cts.billingservice.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionStatusUpdateRequest {
    private Long subscriptionId;
    private String status; // "ACTIVE" or "SUSPENDED"
}
