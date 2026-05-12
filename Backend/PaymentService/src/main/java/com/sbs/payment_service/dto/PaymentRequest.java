package com.sbs.payment_service.dto;

import lombok.Data;

@Data
public class PaymentRequest {

    private String invoiceId;
    private Double amount;
    private String currency;
    private String idempotencyKey;
    private String provider;  //upi,netbanking
}