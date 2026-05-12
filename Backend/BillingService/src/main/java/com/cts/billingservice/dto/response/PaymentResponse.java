package com.cts.billingservice.dto.response;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    private Long invoiceId;
    private String status;
    private String providerPaymentId;
    private String message;
}