package com.sbs.payment_service.repository;

import com.sbs.payment_service.model.PaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {

    // Idempotency check (CRITICAL)
    Optional<PaymentAttempt> findByIdempotencyKey(String idempotencyKey);
}