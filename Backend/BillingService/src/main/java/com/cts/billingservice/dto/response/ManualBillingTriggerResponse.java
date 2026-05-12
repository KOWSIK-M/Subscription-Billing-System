package com.cts.billingservice.dto.response;

import com.cts.billingservice.dto.request.PaymentChargeRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ManualBillingTriggerResponse {
    private boolean success;
    private String message;
    private Long subscriptionId;
    private String paymentServiceEndpoint;
    private PaymentChargeRequest paymentRequest;
    private String error;
}

