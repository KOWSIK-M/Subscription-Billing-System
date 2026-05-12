//this class simulates the real payment gateway like Paypal, Strip etc
package com.sbs.payment_service.service;

import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.enums.PaymentStatus;
import com.sbs.payment_service.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProviderSimulator {

    private final PaymentRepository paymentRepo;
    private final PaymentWebhookService webhookService;
    private final PaymentValidator validator; // using again to recheck the constraints, async codee must be defensive

    @Async // run method in different thread
    public void processAsync(Long paymentId) {

        try {
            // Step1: Payment is already INITIATED
            // wait 15 seconds before moving to PROCESSING (simulates real world delay)
            log.info("Payment {} is INITIATED, waiting 15s before PROCESSING...", paymentId);
            Thread.sleep(15000);

            // refetching because the payment maybe changed in db
            Payment payment = paymentRepo.findById(paymentId)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));

            // Step 2: INITIATED to PROCESSING
            payment.setStatus(PaymentStatus.PROCESSING);
            payment.setUpdatedAt(LocalDateTime.now());
            paymentRepo.save(payment);

            log.info("Payment {} moved to PROCESSING, waiting 15s before webhook...", paymentId);
            // Step 3: wait another 15 seconds
            Thread.sleep(15000);

            log.info("Processing delay done for payment {}, calling webhook...", paymentId);

            // Step 4: refetch again and determine result
            payment = paymentRepo.findById(paymentId)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));

            String status; // use this instead of the PaymentStatus because webhook send JSON string

            try {
                validator.validateBasic(payment);
                status = applyProviderRules(payment);
            } catch (Exception e) {
                status = "FAILED";
            }

            // Step 5: calling WEBHOOK to triggers callback to BillingService
            // it gives decoupling, retry mechanism and realistic architecture
            webhookService.handleWebhook(
                    paymentId,
                    generateProviderPaymentId(payment),
                    status
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String applyProviderRules(Payment payment) {

        String provider = payment.getProvider().toUpperCase();
        switch (provider) {
            case "UPI":
                return payment.getAmount() > 50000 ? "FAILED" : "SUCCESS";

            case "NETBANKING":
                if (payment.getAmount() > 100000) return "FAILED";
                if (payment.getAmount() % 13 == 0) return "FAILED";
                return "SUCCESS";

            default:
                throw new RuntimeException("Unsupported provider");
        }
    }

    // generating random payment provider id
    private String generateProviderPaymentId(Payment payment) {
        return payment.getProvider().toUpperCase() + "_" +
                UUID.randomUUID().toString().substring(0, 8);
    }
}
