package com.cts.billingservice.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiatePlanPaymentResponse {
    private boolean success;
    private String message;
    private String invoiceNumber;
    private BigDecimal amount;
    private String currency;
    private Long planId;
    private String error;
}
