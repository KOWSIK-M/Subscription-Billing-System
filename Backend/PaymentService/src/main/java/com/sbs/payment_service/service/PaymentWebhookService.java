package com.sbs.payment_service.service;

import com.sbs.payment_service.dto.BillingPaymentStatusCallbackRequest;
import com.sbs.payment_service.exception.PaymentNotFoundException;
import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.enums.PaymentStatus;
import com.sbs.payment_service.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookService {

    private final PaymentRepository paymentRepo; // for updating final payment state
    private final BillingCallbackClient billingCallbackClient; //for notify billing system
    //entry method for webhook
    public void handleWebhook(Long paymentId,
                              String providerPaymentId,
                              String status) {

        log.info("Webhook received for payment {}", paymentId);

        Payment payment = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found"));

        // ignore if payment already completed
        if (payment.getStatus() == PaymentStatus.SUCCESS ||
                payment.getStatus() == PaymentStatus.FAILED) {

            log.warn("Ignoring webhook. Already completed.");
            return;
        }

        payment.setProviderPaymentId(providerPaymentId);
        payment.setStatus(PaymentStatus.valueOf(status)); // convert string back to the string language enum
        payment.setUpdatedAt(LocalDateTime.now());
        // this is where payment becomes final
        paymentRepo.save(payment);

        log.info("Payment {} updated to {}", paymentId, status);
        // only notify using BillingCallbackClient if status is final
        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.FAILED) {
            billingCallbackClient.sendFinalStatus(
                    BillingPaymentStatusCallbackRequest.builder()
                            .invoiceId(payment.getInvoiceId())
                            .paymentId(payment.getId())
                            .status(payment.getStatus().name())
                            .providerPaymentId(payment.getProviderPaymentId())
                            .build());
        }
    }
}
