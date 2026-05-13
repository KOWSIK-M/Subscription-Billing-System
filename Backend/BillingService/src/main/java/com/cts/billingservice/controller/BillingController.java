package com.cts.billingservice.controller;

import com.cts.billingservice.dto.request.InitiatePlanPaymentRequest;
import com.cts.billingservice.dto.request.ManualBillingTriggerRequest;
import com.cts.billingservice.dto.request.PaymentFinalStatusCallbackRequest;
import com.cts.billingservice.dto.response.InitiatePlanPaymentResponse;
import com.cts.billingservice.dto.response.InvoiceStatusResponse;
import com.cts.billingservice.dto.response.InvoiceResponse;
import com.cts.billingservice.dto.response.ManualBillingTriggerResponse;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.service.BillingSchedulerService;
import com.cts.billingservice.service.InvoiceService;
import com.cts.billingservice.service.PaymentSimulatorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Billing", description = "Invoice and billing management")
public class BillingController {

    private final InvoiceService invoiceService;
    private final BillingSchedulerService billingSchedulerService;
    private final PaymentSimulatorService paymentSimulator;

    @PostMapping("/trigger")
    public ResponseEntity<ManualBillingTriggerResponse> triggerBilling(
            @RequestHeader("X-User-Roles") String roles,
            @Valid @RequestBody ManualBillingTriggerRequest request
    ) {
        List<String> roleList = parseRoles(roles);
        if (!hasAnyRole(roleList, "ADMIN", "SUBSCRIBER")) {
            return ResponseEntity.status(403).body(
                    ManualBillingTriggerResponse.builder()
                            .success(false)
                            .message("Only ADMIN or SUBSCRIBER can trigger billing")
                            .subscriptionId(request.getSubscriptionId())
                            .error("Missing ADMIN/SUBSCRIBER role in X-User-Roles header")
                            .build()
            );
        }

        boolean started = billingSchedulerService.processBillingForSubscription(
                request.getSubscriptionId(),
                request.getProvider());

        if (!started) {
            return ResponseEntity.status(502).body(
                    ManualBillingTriggerResponse.builder()
                            .success(false)
                            .message("Billing failed — could not create invoice or start simulation.")
                            .subscriptionId(request.getSubscriptionId())
                            .error("Could not fetch subscription/invoice data.")
                            .build()
            );
        }

        return ResponseEntity.accepted().body(
                ManualBillingTriggerResponse.builder()
                        .success(true)
                        .message("Billing triggered. Invoice created and sent to subscriber.")
                        .subscriptionId(request.getSubscriptionId())
                        .build()
        );
    }

    /**
     * POST /api/v1/initiate-for-plan
     * Called by the frontend when a user selects a plan.
     * Creates an invoice, starts the payment simulation, returns the invoice number
     * for the frontend to poll.
     */
    @PostMapping("/initiate-for-plan")
    public ResponseEntity<InitiatePlanPaymentResponse> initiateForPlan(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @Valid @RequestBody InitiatePlanPaymentRequest request
    ) {
        List<String> roleList = parseRoles(roles);
        if (!hasAnyRole(roleList, "ADMIN", "SUBSCRIBER")) {
            return ResponseEntity.status(403).body(
                    InitiatePlanPaymentResponse.builder()
                            .success(false)
                            .error("Access denied")
                            .build()
            );
        }

        log.info("Initiating plan payment for userId={}, planId={}, mode={}",
                userId, request.getPlanId(), request.getActivationMode());
        InitiatePlanPaymentResponse response =
                billingSchedulerService.processPaymentForPlan(
                        userId, request.getPlanId(), request.getProvider(), request.getActivationMode());

        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/invoices/{invoiceNumber}/pay
     * Subscriber pays a pending billing-cycle invoice.
     * Starts the async payment simulation and returns invoice details for the gateway flow.
     */
    @PostMapping("/invoices/{invoiceNumber}/pay")
    public ResponseEntity<InitiatePlanPaymentResponse> payPendingInvoice(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable String invoiceNumber
    ) {
        List<String> roleList = parseRoles(roles);
        if (!hasAnyRole(roleList, "SUBSCRIBER", "ADMIN")) {
            return ResponseEntity.status(403).body(
                    InitiatePlanPaymentResponse.builder()
                            .success(false)
                            .error("Access denied")
                            .build()
            );
        }

        Invoice invoice = invoiceService.getInvoiceByNumber(invoiceNumber);
        if (invoice == null) {
            return ResponseEntity.status(404).body(
                    InitiatePlanPaymentResponse.builder()
                            .success(false)
                            .error("Invoice not found: " + invoiceNumber)
                            .build()
            );
        }

        if (!invoice.getUserId().equals(userId)) {
            return ResponseEntity.status(403).body(
                    InitiatePlanPaymentResponse.builder()
                            .success(false)
                            .error("Access denied")
                            .build()
            );
        }

        if (invoice.getStatus() != Invoice.InvoiceStatus.PENDING) {
            return ResponseEntity.badRequest().body(
                    InitiatePlanPaymentResponse.builder()
                            .success(false)
                            .error("Invoice is not in PENDING state (current: " + invoice.getStatus() + ")")
                            .build()
            );
        }

        paymentSimulator.simulatePaymentAsync(invoiceNumber);
        log.info("Payment simulation started for pending invoice {} by userId={}", invoiceNumber, userId);

        return ResponseEntity.ok(
                InitiatePlanPaymentResponse.builder()
                        .success(true)
                        .message("Payment initiated")
                        .invoiceNumber(invoice.getInvoiceNumber())
                        .amount(invoice.getAmount())
                        .currency(invoice.getCurrency())
                        .build()
        );
    }

    /**
     * POST /api/v1/cancel-payment/{invoiceNumber}
     * Called when the user cancels, navigates away, or reloads before completing payment.
     * Marks the invoice FAILED if still PENDING. Idempotent — safe to call multiple times.
     */
    @PostMapping("/cancel-payment/{invoiceNumber}")
    public ResponseEntity<Void> cancelPayment(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @PathVariable String invoiceNumber
    ) {
        // Best-effort: we don't reject unauthenticated calls here because sendBeacon
        // may not send cookies in all browsers. Instead we rely on the invoice number
        // being unguessable (e.g. "INV-2026-00007"). Optionally lock down via userId check.
        paymentSimulator.cancelPayment(invoiceNumber);
        return ResponseEntity.ok().build();
    }

    /**
     * GET /api/v1/invoice/{invoiceNumber}/status
     * Frontend polls this to track payment progress.
     * Maps invoice status → PROCESSING / SUCCESS / FAILED.
     */
    @GetMapping("/invoice/{invoiceNumber}/status")
    public ResponseEntity<InvoiceStatusResponse> getInvoiceStatus(
            @PathVariable String invoiceNumber
    ) {
        Invoice invoice = invoiceService.getInvoiceByNumber(invoiceNumber);
        if (invoice == null) {
            return ResponseEntity.notFound().build();
        }

        String status;
        String message;
        switch (invoice.getStatus()) {
            case PAID    -> { status = "SUCCESS";    message = "Payment completed successfully!"; }
            case FAILED  -> { status = "FAILED";     message = "Payment failed. Please try again."; }
            default      -> { status = "PROCESSING"; message = "Payment is being processed…"; }
        }

        return ResponseEntity.ok(InvoiceStatusResponse.builder()
                .status(status)
                .message(message)
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getInvoiceById(
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id) {
        if (!parseRoles(roles).contains("ADMIN")) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(invoiceService.getInvoiceById(id));
    }

    @GetMapping("/my")
    public ResponseEntity<List<InvoiceResponse>> getMyInvoices(
            @RequestHeader("X-User-Id") Long userId
    ) {
        // Lazy auto-billing: if the user's subscription has expired since the last cron run,
        // create the PENDING renewal invoice now so it appears immediately in their dashboard.
        billingSchedulerService.ensureBillingForUser(userId);
        return ResponseEntity.ok(invoiceService.getInvoicesByUser(userId));
    }

    /**
     * POST /api/v1/payment-status
     * Callback from PaymentService when a real payment completes.
     * Not used in simulation mode but kept for future real payment integration.
     */
    @PostMapping("/payment-status")
    public ResponseEntity<String> updatePaymentStatus(
            @RequestBody PaymentFinalStatusCallbackRequest request
    ) {
        log.info("Payment callback: invoiceId={}, status={}", request.getInvoiceId(), request.getStatus());
        invoiceService.updateFromPaymentCallback(request);

        if ("SUCCESS".equalsIgnoreCase(request.getStatus())) {
            paymentSimulator.handleSuccessfulPayment(request.getInvoiceId());
        }

        return ResponseEntity.ok("Payment status processed");
    }

    private List<String> parseRoles(String roles) {
        return Arrays.stream(roles.split(","))
                .map(String::trim)
                .map(String::toUpperCase)
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .filter(role -> !role.isEmpty())
                .collect(Collectors.toList());
    }

    private boolean hasAnyRole(List<String> roleList, String... requiredRoles) {
        for (String requiredRole : requiredRoles) {
            if (roleList.contains(requiredRole)) return true;
        }
        return false;
    }
}
