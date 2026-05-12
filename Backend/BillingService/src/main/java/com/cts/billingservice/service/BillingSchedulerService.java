package com.cts.billingservice.service;

import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.request.PaymentChargeRequest;
import com.cts.billingservice.dto.response.InitiatePlanPaymentResponse;
import com.cts.billingservice.dto.response.PlanResponse;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import com.cts.billingservice.entity.BillingCycle;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.repository.BillingCycleRepository;

import java.math.BigDecimal;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingSchedulerService {

    private final SubscriptionServiceClient subscriptionServiceClient;
    private final InvoiceService invoiceService;
    private final PaymentOrchestrator paymentOrchestrator;
    private final PaymentSimulatorService paymentSimulator;
    private final BillingCycleRepository billingCycleRepository;

    @Scheduled(cron = "0 0 1 * * *")
    @CircuitBreaker(name = "subscriptionService")
    public void runDailyBillingCycle() {
        log.info("Daily billing cycle started");
        List<SubscriptionResponse> dueSubscriptions = subscriptionServiceClient.getSubscriptionsDueToday();
        log.info("Found {} subscriptions due today", dueSubscriptions.size());
        for (SubscriptionResponse subscription : dueSubscriptions) {
            try {
                processBillingForSubscription(subscription.getId());
            } catch (Exception e) {
                log.error("Billing failed for subscriptionId {}: {}", subscription.getId(), e.getMessage());
            }
        }
        log.info("Daily billing cycle finished");
    }

    @CircuitBreaker(name = "subscriptionService")
    public PaymentChargeRequest processBillingForSubscription(Long subscriptionId) {
        return processBillingForSubscription(subscriptionId, null);
    }

    @CircuitBreaker(name = "subscriptionService")
    public PaymentChargeRequest processBillingForSubscription(Long subscriptionId, String provider) {
        log.info("Processing billing for subscriptionId: {}", subscriptionId);

        BillingCycle cycle = BillingCycle.builder()
                .subscriptionId(subscriptionId)
                .status(BillingCycle.CycleStatus.INITIATED)
                .build();
        billingCycleRepository.save(cycle);

        try {
            SubscriptionResponse subscription = subscriptionServiceClient.getSubscriptionById(subscriptionId);
            if (subscription == null) {
                log.error("Subscription {} not found — fallback returned null", subscriptionId);
                cycle.setStatus(BillingCycle.CycleStatus.FAILED);
                billingCycleRepository.save(cycle);
                return null;
            }

            Invoice invoice = invoiceService.createInvoice(subscription);
            cycle.setInvoiceId(invoice.getId());

            PaymentChargeRequest paymentRequest = paymentOrchestrator.initiatePayment(invoice, provider);
            cycle.setStatus(BillingCycle.CycleStatus.COMPLETED);
            log.info("Billing completed for subscriptionId: {}", subscriptionId);
            return paymentRequest;

        } catch (Exception ex) {
            cycle.setStatus(BillingCycle.CycleStatus.FAILED);
            log.error("Billing failed for subscriptionId {}: {}", subscriptionId, ex.getMessage());
            return null;
        } finally {
            billingCycleRepository.save(cycle);
        }
    }

    /**
     * Initiates billing for a brand-new subscription (no subscriptionId yet).
     * Stores planId + activationMode on the invoice, then starts an async simulation
     * that marks the invoice PAID and creates the subscription after 5 seconds.
     */
    public InitiatePlanPaymentResponse processPaymentForPlan(Long userId, Long planId, String provider, String activationMode) {
        log.info("Initiating plan payment: userId={}, planId={}, mode={}", userId, planId, activationMode);

        PlanResponse plan = subscriptionServiceClient.getPlanById(planId);
        if (plan == null) {
            log.error("Plan {} not found or SubscriptionService unavailable", planId);
            return InitiatePlanPaymentResponse.builder()
                    .success(false)
                    .error("Plan not found. Please try again.")
                    .build();
        }

        SubscriptionResponse.PlanDto planDto = SubscriptionResponse.PlanDto.builder()
                .id(plan.getId())
                .name(plan.getName())
                .price(BigDecimal.valueOf(plan.getPrice()))
                .billingCycle(plan.getBillingCycle())
                .category(plan.getCategory())
                .tier(plan.getTier())
                .active(plan.isActive())
                .build();

        SubscriptionResponse syntheticSub = SubscriptionResponse.builder()
                .id(0L)
                .userId(userId)
                .plan(planDto)
                .status("PENDING")
                .build();

        BillingCycle cycle = BillingCycle.builder()
                .subscriptionId(0L)
                .status(BillingCycle.CycleStatus.INITIATED)
                .build();
        billingCycleRepository.save(cycle);

        try {
            Invoice invoice = invoiceService.createInvoice(syntheticSub);
            invoiceService.updatePlanContext(invoice.getId(), planId,
                    activationMode != null ? activationMode.toUpperCase() : "IMMEDIATE");
            cycle.setInvoiceId(invoice.getId());
            cycle.setStatus(BillingCycle.CycleStatus.COMPLETED);

            // Kick off async simulation — completes in ~5s, marks PAID, creates subscription
            paymentSimulator.simulatePaymentAsync(invoice.getInvoiceNumber());

            log.info("Payment simulation queued for planId={}, invoiceNumber={}", planId, invoice.getInvoiceNumber());
            return InitiatePlanPaymentResponse.builder()
                    .success(true)
                    .message("Payment simulation started.")
                    .invoiceNumber(invoice.getInvoiceNumber())
                    .amount(invoice.getAmount())
                    .currency(invoice.getCurrency())
                    .planId(planId)
                    .build();

        } catch (Exception ex) {
            cycle.setStatus(BillingCycle.CycleStatus.FAILED);
            log.error("Failed to initiate payment for planId={}: {}", planId, ex.getMessage());
            return InitiatePlanPaymentResponse.builder()
                    .success(false)
                    .error("Payment initiation failed: " + ex.getMessage())
                    .build();
        } finally {
            billingCycleRepository.save(cycle);
        }
    }
}
