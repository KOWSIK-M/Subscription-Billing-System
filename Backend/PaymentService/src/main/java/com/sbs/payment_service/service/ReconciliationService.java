package com.sbs.payment_service.service;

import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.enums.PaymentStatus;
import com.sbs.payment_service.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReconciliationService {

    private final PaymentRepository paymentRepo;

    @Scheduled(fixedDelay = 180000) // runs every 3 minutes (hardcoded, not from properties)
    public void reconcile() {

        log.info("Running reconciliation...");

        List<Payment> stuck = paymentRepo.findByStatusIn(
                List.of(PaymentStatus.INITIATED, PaymentStatus.PROCESSING));

        int markedFailed = 0;
        for (Payment p : stuck) {

            if (p.getUpdatedAt().isBefore(
                    LocalDateTime.now().minusSeconds(20))) {

                log.warn("Payment {} stuck in {}. Marking FAILED.", p.getId(), p.getStatus());

                p.setStatus(PaymentStatus.FAILED);
                p.setUpdatedAt(LocalDateTime.now());

                paymentRepo.save(p);
                markedFailed++;
            }
        }
        log.info("Reconciliation completed. {} payments checked, {} marked FAILED.", stuck.size(), markedFailed);
    }
}