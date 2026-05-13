package com.cts.billingservice.service;

import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.response.InitiatePlanPaymentResponse;
import com.cts.billingservice.dto.response.PlanResponse;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import com.cts.billingservice.entity.BillingCycle;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.repository.BillingCycleRepository;
import com.cts.billingservice.repository.InvoiceRepository;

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
    private final BillingCycleRepository billingCycleRepository;
    private final InvoiceRepository invoiceRepository;

    @Scheduled(cron = "0 24 21 * * *")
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

    /**
     * Lazy auto-billing for a specific subscriber.
     * Called whenever the subscriber loads their dashboard / invoice list, so that
     * a due renewal invoice appears IMMEDIATELY the moment their plan expires —
     * without waiting for the next daily cron tick.
     *
     * Skips subscriptions that already have an open PENDING invoice, so this is
     * idempotent and safe to call on every dashboard refresh.
     */
    public void ensureBillingForUser(Long userId) {
        try {
            List<SubscriptionResponse> dueSubs = subscriptionServiceClient.getSubscriptionsDueToday();
            for (SubscriptionResponse sub : dueSubs) {
                if (sub.getUserId() == null || !sub.getUserId().equals(userId)) continue;
                if (invoiceRepository.existsBySubscriptionIdAndStatus(sub.getId(), Invoice.InvoiceStatus.PENDING)) {
                    continue; // already has a due bill — don't duplicate
                }
                log.info("ensureBillingForUser: creating renewal invoice for userId={}, subscriptionId={}",
                        userId, sub.getId());
                processBillingForSubscription(sub.getId());
            }
        } catch (Exception e) {
            log.error("ensureBillingForUser failed for userId={}: {}", userId, e.getMessage());
        }
    }

    @CircuitBreaker(name = "subscriptionService")
    public boolean processBillingForSubscription(Long subscriptionId) {
        return processBillingForSubscription(subscriptionId, null);
    }

    /**
     * Creates a PENDING renewal invoice for an existing subscription.
     * The invoice is left PENDING so the subscriber can see it as a due bill on their
     * dashboard and pay it manually via the Pay Bill page.
     * Payment simulation (and nextBillingDate advance) happens only when the subscriber
     * clicks "Pay" on the payment-gateway page (POST /api/v1/invoices/{invoiceNumber}/pay).
     * Used by both the daily cron and the admin manual-trigger endpoint.
     */
    @CircuitBreaker(name = "subscriptionService")
    public boolean processBillingForSubscription(Long subscriptionId, String provider) {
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
                return false;
            }

            Invoice invoice = invoiceService.createInvoice(subscription);
            cycle.setInvoiceId(invoice.getId());
            cycle.setStatus(BillingCycle.CycleStatus.COMPLETED);

            // SubscriptionService auto-flips status ACTIVE → EXPIRED whenever a
            // subscription is read past its nextBillingDate — no extra call needed.

            log.info("Renewal invoice {} created for subscriptionId: {} — awaiting subscriber payment",
                    invoice.getInvoiceNumber(), subscriptionId);
            return true;

        } catch (Exception ex) {
            cycle.setStatus(BillingCycle.CycleStatus.FAILED);
            log.error("Billing failed for subscriptionId {}: {}", subscriptionId, ex.getMessage());
            return false;
        } finally {
            billingCycleRepository.save(cycle);
        }
    }

    /**
     * Creates an invoice for a brand-new plan subscription (no subscriptionId yet).
     * Does NOT start the payment simulation — the simulation is started only when
     * the user explicitly clicks "Pay" on the payment-gateway page.
     */
    public InitiatePlanPaymentResponse processPaymentForPlan(Long userId, Long planId, String provider, String activationMode) {
        log.info("Creating plan invoice: userId={}, planId={}, mode={}", userId, planId, activationMode);

        BillingCycle cycle = null;
        try {
            PlanResponse plan;
            try {
                plan = subscriptionServiceClient.getPlanById(planId);
            } catch (Exception feignEx) {
                log.error("Failed to fetch plan {} from SubscriptionService: {}", planId, feignEx.getMessage());
                plan = null;
            }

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

            cycle = BillingCycle.builder()
                    .subscriptionId(0L)
                    .status(BillingCycle.CycleStatus.INITIATED)
                    .build();
            billingCycleRepository.save(cycle);

            Invoice invoice = invoiceService.createInvoice(syntheticSub);
            invoiceService.updatePlanContext(invoice.getId(), planId,
                    activationMode != null ? activationMode.toUpperCase() : "IMMEDIATE");
            cycle.setInvoiceId(invoice.getId());
            cycle.setStatus(BillingCycle.CycleStatus.COMPLETED);

            // Simulation is NOT started here — it starts when the user clicks "Pay"
            // on the payment-gateway page (via POST /api/v1/invoices/{invoiceNumber}/pay).
            log.info("Invoice {} created for planId={}. Awaiting user payment confirmation.", invoice.getInvoiceNumber(), planId);

            return InitiatePlanPaymentResponse.builder()
                    .success(true)
                    .message("Invoice created. Proceed to payment.")
                    .invoiceNumber(invoice.getInvoiceNumber())
                    .amount(invoice.getAmount())
                    .currency(invoice.getCurrency())
                    .planId(planId)
                    .build();

        } catch (Exception ex) {
            if (cycle != null) {
                cycle.setStatus(BillingCycle.CycleStatus.FAILED);
            }
            log.error("Failed to create invoice for planId={}: {}", planId, ex.getMessage(), ex);
            return InitiatePlanPaymentResponse.builder()
                    .success(false)
                    .error("Payment initiation failed. Please try again.")
                    .build();
        } finally {
            if (cycle != null && cycle.getId() != null) {
                try {
                    billingCycleRepository.save(cycle);
                } catch (Exception saveEx) {
                    log.error("Failed to update BillingCycle status: {}", saveEx.getMessage());
                }
            }
        }
    }
}
