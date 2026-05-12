package com.cts.billingservice.service;

import com.cts.billingservice.client.PaymentServiceClient;
import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.request.PaymentChargeRequest;
import com.cts.billingservice.dto.request.SubscriptionStatusUpdateRequest;
import com.cts.billingservice.entity.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentOrchestrator {

    private final PaymentServiceClient paymentClient;
    private final SubscriptionServiceClient subscriptionClient;

    @Value("${billing.payment.default-provider:UPI}")
    private String defaultProvider;

    public PaymentChargeRequest initiatePayment(Invoice invoice) {
        return initiatePayment(invoice, null);
    }

    public PaymentChargeRequest initiatePayment(Invoice invoice, String provider) {
        log.info("Initiating payment for invoice: {}", invoice.getInvoiceNumber());

        String resolvedProvider = resolveProvider(provider);

        PaymentChargeRequest request = PaymentChargeRequest.builder()
                .invoiceId(invoice.getInvoiceNumber())
                .userId(invoice.getUserId())
                .amount(invoice.getAmount())
                .currency(invoice.getCurrency())
                .idempotencyKey(UUID.randomUUID().toString())
                .provider(resolvedProvider)
                .build();

        paymentClient.charge(request);
        log.info("Payment request sent for invoice {}. Final status will be updated by callback.",
                invoice.getInvoiceNumber());
        return request;
    }

    private String resolveProvider(String provider) {
        String value = provider;
        if (value == null || value.isBlank()) {
            value = defaultProvider;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!"UPI".equals(normalized) && !"NETBANKING".equals(normalized)) {
            throw new IllegalArgumentException("Provider must be UPI or NETBANKING");
        }
        return normalized;
    }

    private void notifySubscriptionService(Long subscriptionId, String status) {
        try {
            SubscriptionStatusUpdateRequest statusRequest = SubscriptionStatusUpdateRequest.builder()
                    .subscriptionId(subscriptionId)
                    .status(status)
                    .build();

            subscriptionClient.updateStatus(statusRequest);
            log.info("Notified Subscription Service: subscriptionId={}, status={}", subscriptionId, status);
        } catch (Exception e) {
            // Don't let notification failure break the payment flow
            log.error("Failed to notify Subscription Service for subscriptionId={}: {}",
                    subscriptionId, e.getMessage());
        }
    }
}