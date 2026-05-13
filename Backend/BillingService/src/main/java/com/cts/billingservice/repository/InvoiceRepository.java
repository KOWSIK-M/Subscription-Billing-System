package com.cts.billingservice.repository;

import com.cts.billingservice.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByUserId(Long userId);
    List<Invoice> findBySubscriptionId(Long subscriptionId);
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    boolean existsBySubscriptionIdAndStatus(Long subscriptionId, Invoice.InvoiceStatus status);
}