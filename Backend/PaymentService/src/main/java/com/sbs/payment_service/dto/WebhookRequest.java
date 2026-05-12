package com.sbs.payment_service.dto;

import lombok.Data;

@Data
public class WebhookRequest {

    private String invoiceId;
    private String providerPaymentId;
    private String status;  //success,failed
}