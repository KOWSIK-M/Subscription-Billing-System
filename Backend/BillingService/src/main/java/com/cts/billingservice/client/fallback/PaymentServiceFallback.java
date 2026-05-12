package com.cts.billingservice.client.fallback;

import com.cts.billingservice.client.PaymentServiceClient;
import com.cts.billingservice.dto.request.PaymentChargeRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PaymentServiceFallback implements PaymentServiceClient {

    @Override
    public void charge(PaymentChargeRequest request) {
        log.warn("Payment Service unavailable — fallback for invoiceId: {}", request.getInvoiceId());
    }
}
