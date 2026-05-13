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

            // Guard: if the invoice was cancelled/failed while we were sleeping, do not override it.
            if (invoice.getStatus() != Invoice.InvoiceStatus.PENDING) {
                log.info("simulatePayment: invoice {} is {} (not PENDING) — skipping PAID transition",
                        invoiceNumber, invoice.getStatus());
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
                if (inv != null && inv.getStatus() == Invoice.InvoiceStatus.PENDING) {
                    invoiceService.markAsFailed(inv.getId());
                }
            } catch (Exception ignored) { }
        }
    }

    /**
     * Cancels a pending invoice — called when the user abandons the payment flow.
     * No-ops if the invoice is already in a final state (PAID, FAILED).
     */
    public void cancelPayment(String invoiceNumber) {
        Invoice invoice = invoiceService.getInvoiceByNumber(invoiceNumber);
        if (invoice == null) {
            log.warn("cancelPayment: invoice {} not found", invoiceNumber);
            return;
        }
        if (invoice.getStatus() != Invoice.InvoiceStatus.PENDING) {
            log.info("cancelPayment: invoice {} already in state {}, ignoring", invoiceNumber, invoice.getStatus());
            return;
        }
        invoiceService.markAsFailed(invoice.getId());
        log.info("Invoice {} marked FAILED (user cancelled/abandoned payment)", invoiceNumber);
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

        log.info("handleSuccessfulPayment: invoice={}, subscriptionId={}, planId={}",
                invoiceNumber, invoice.getSubscriptionId(), invoice.getPlanId());

        // Renewal invoice — advance nextBillingDate
        if (invoice.getSubscriptionId() != null && invoice.getSubscriptionId() != 0L) {
            try {
                subscriptionServiceClient.renewSubscription(invoice.getSubscriptionId());
                log.info("handleSuccessfulPayment: subscription {} nextBillingDate advanced", invoice.getSubscriptionId());
            } catch (Exception e) {
                log.error("handleSuccessfulPayment: CRITICAL — failed to advance nextBillingDate for subscriptionId={}: {}",
                        invoice.getSubscriptionId(), e.getMessage(), e);
            }
            return;
        }

        // New-plan invoice — create the subscription
        if (invoice.getPlanId() == null) {
            log.warn("handleSuccessfulPayment: planId is null for invoice {} — skipping", invoiceNumber);
            return;
        }

        InternalSubscribeRequest req = InternalSubscribeRequest.builder()
                .userId(invoice.getUserId())
                .planId(invoice.getPlanId())
                .build();
        try {
            subscriptionServiceClient.internalSubscribe(req);
            log.info("handleSuccessfulPayment: subscription created for invoice={}, userId={}, planId={}",
                    invoiceNumber, req.getUserId(), req.getPlanId());
        } catch (Exception e) {
            log.error("handleSuccessfulPayment: internalSubscribe FAILED for invoice={}: {}", invoiceNumber, e.getMessage(), e);
        }
    }
}
