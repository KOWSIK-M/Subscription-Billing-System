package com.sbs.payment_service.controller;

import com.sbs.payment_service.dto.PaymentRequest;
import com.sbs.payment_service.dto.PaymentResponse;
import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.service.PaymentService;
import com.sbs.payment_service.service.PaymentWebhookService;
import com.sbs.payment_service.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentWebhookService webhookService;
    private final ReconciliationService reconciliationService;

    // CREATE PAYMENT
    @PostMapping("/charge")
    public PaymentResponse charge(@RequestBody PaymentRequest request) {
        return paymentService.charge(request);
    }

    // GET PAYMENT BY ID
    @GetMapping("/{id}")
    public PaymentResponse getById(@PathVariable Long id) {

        Payment p = paymentService.getById(id);

        return PaymentResponse.builder()
                .paymentId(p.getId())
                .providerPaymentId(p.getProviderPaymentId())
                .status(p.getStatus().name())
                .build();
    }

    //GET PAYMENTS BY INVOICE ID
    @GetMapping("/invoice/{invoiceId}")
    public List<PaymentResponse> getByInvoice(@PathVariable String invoiceId) {

        return paymentService.getByInvoiceId(invoiceId)
                .stream()
                .map(p -> PaymentResponse.builder()
                        .paymentId(p.getId())
                        .providerPaymentId(p.getProviderPaymentId())
                        .status(p.getStatus().name())
                        .build())
                .toList();
    }


    // get the lastest payment for an invoice
    @GetMapping("/invoice/{invoiceId}/latest")
    public PaymentResponse getLatest(@PathVariable String invoiceId) {

        Payment p = paymentService.getLatestByInvoiceId(invoiceId);

        return PaymentResponse.builder()
                .paymentId(p.getId())
                .providerPaymentId(p.getProviderPaymentId())
                .status(p.getStatus().name())
                .build();
    }

    // WEBHOOK (PROVIDER CALLBACK)
    @PostMapping("/webhook")
    public String webhook(@RequestParam Long paymentId,
                          @RequestParam String providerPaymentId,
                          @RequestParam String status) {

        webhookService.handleWebhook(paymentId, providerPaymentId, status);
        return "Webhook processed";
    }

    //  MANUAL RECONCILIATION
    @PostMapping("/reconcile")
    public String reconcile() {
        reconciliationService.reconcile();
        return "Reconciliation triggered";
    }
}