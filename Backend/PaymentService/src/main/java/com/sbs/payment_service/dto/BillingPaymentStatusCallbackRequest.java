package com.sbs.payment_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillingPaymentStatusCallbackRequest {
    private String invoiceId;
    private Long paymentId;
    private String status;
    private String providerPaymentId;
}

