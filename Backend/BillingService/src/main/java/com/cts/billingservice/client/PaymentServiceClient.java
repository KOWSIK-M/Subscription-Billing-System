package com.cts.billingservice.client;

import com.cts.billingservice.client.fallback.PaymentServiceFallback;
import com.cts.billingservice.dto.request.PaymentChargeRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "PAYMENT-SERVICE",
        url = "${payment.service.base-url:http://localhost:2004}",
        fallback = PaymentServiceFallback.class
)
public interface PaymentServiceClient {

    @PostMapping("/payments/charge")
    void charge(@RequestBody PaymentChargeRequest request);
}
