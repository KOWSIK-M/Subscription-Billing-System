package com.sbs.payment_service.repository;

import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Find payment by invoiceId (VERY IMPORTANT)
    List<Payment> findByInvoiceId(String invoiceId);

    // Used in reconciliation (optional but useful)
    List<Payment> findByStatus(PaymentStatus status);

    // Used in reconciliation to check multiple statuses at once
    List<Payment> findByStatusIn(List<PaymentStatus> statuses);


    // Check if already successful payment exists for invoice
    boolean existsByInvoiceIdAndStatus(String invoiceId, PaymentStatus status);

    // get the latest payment
    Optional<Payment> findTopByInvoiceIdOrderByCreatedAtDesc(String invoiceId);
}