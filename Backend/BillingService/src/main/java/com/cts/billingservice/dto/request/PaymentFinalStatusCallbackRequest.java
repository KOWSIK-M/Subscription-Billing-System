package com.cts.billingservice.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentFinalStatusCallbackRequest {
    private String invoiceId;
    private Long paymentId;
    private String status;
    private String providerPaymentId;
}

