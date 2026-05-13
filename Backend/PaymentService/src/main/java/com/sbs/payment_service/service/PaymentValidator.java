package com.sbs.payment_service.service;

import com.sbs.payment_service.model.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentValidator {

    public void validateBasic(Payment payment) {

        if (payment.getAmount() == null || payment.getAmount() <= 0) {
            throw new RuntimeException("Invalid amount");
        }

        if (payment.getCurrency() == null || payment.getCurrency().isEmpty()) {
            throw new RuntimeException("Currency is required");
        }

        if (!"INR".equals(payment.getCurrency().toUpperCase())) {
            throw new RuntimeException("Unsupported currency: " + payment.getCurrency() + ". Only INR is supported.");
        }

        if (payment.getProvider() == null || payment.getProvider().isBlank()) {
            throw new RuntimeException("Provider is required");
        }

        String provider = payment.getProvider().toUpperCase();
        if (!"UPI".equals(provider) && !"NETBANKING".equals(provider)) {
            throw new RuntimeException("Unsupported provider: " + payment.getProvider() + ". Supported: UPI, NETBANKING");
        }
    }
}