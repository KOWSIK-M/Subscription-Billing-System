package com.cts.billingservice.service;

import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.request.InternalSubscribeRequest;
import com.cts.billingservice.entity.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentSimulatorService {

    private final InvoiceService invoiceService;
    private final SubscriptionServiceClient subscriptionServiceClient;

    /**
     * Simulates an async payment: waits 5 seconds, marks invoice PAID, then creates
     * the subscription server-side. Called instead of the real PaymentService for
     * development/simulation purposes.
     *
     * Must live in a separate bean from the caller so Spring's @Async proxy is applied.
     */
    @Async
    public void simulatePaymentAsync(String invoiceNumber) {
        try {
            log.info("Payment simulation started for invoice {}, completing in 5s…", invoiceNumber);
            Thread.sleep(5000);

            Invoice invoice = invoiceService.getInvoiceByNumber(invoiceNumber);
            if (invoice == null) {
                log.warn("simulatePayment: invoice {} not found, aborting", invoiceNumber);
                return;
            }

            invoiceService.markAsPaid(invoice.getId());
            log.info("Invoice {} marked PAID by simulator", invoiceNumber);

            handleSuccessfulPayment(invoiceNumber);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Payment simulation interrupted for invoice {}", invoiceNumber);
        } catch (Exception e) {
            log.error("Payment simulation failed for invoice {}: {}", invoiceNumber, e.getMessage());
            try {
                Invoice inv = invoiceService.getInvoiceByNumber(invoiceNumber);
                if (inv != null) invoiceService.markAsFailed(inv.getId());
            } catch (Exception ignored) { }
        }
    }

    /**
     * Creates the subscription via Feign after a confirmed payment.
     * Only acts when the invoice was for a new subscription (subscriptionId = 0).
     */
    public void handleSuccessfulPayment(String invoiceNumber) {
        Invoice invoice = invoiceService.getInvoiceByNumber(invoiceNumber);
        if (invoice == null) {
            log.warn("handleSuccessfulPayment: invoice {} not found", invoiceNumber);
            return;
        }
        if (invoice.getSubscriptionId() != 0L || invoice.getPlanId() == null) {
            return; // existing subscription renewal — nothing to create
        }

        InternalSubscribeRequest req = InternalSubscribeRequest.builder()
                .userId(invoice.getUserId())
                .planId(invoice.getPlanId())
                .activationMode(invoice.getActivationMode() != null ? invoice.getActivationMode() : "IMMEDIATE")
                .build();
        try {
            subscriptionServiceClient.internalSubscribe(req);
            log.info("Subscription created: userId={}, planId={}, mode={}",
                    req.getUserId(), req.getPlanId(), req.getActivationMode());
        } catch (Exception e) {
            log.error("Failed to create subscription after payment for invoice {}: {}",
                    invoiceNumber, e.getMessage());
        }
    }
}
