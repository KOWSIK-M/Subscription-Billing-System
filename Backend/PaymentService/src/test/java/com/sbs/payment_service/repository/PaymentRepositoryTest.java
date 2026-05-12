package com.sbs.payment_service.repository;

import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.enums.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
public class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    private Payment createPayment(String invoiceId,
                                  String idempotencyKey,
                                  PaymentStatus status,
                                  String providerPaymentId,
                                  LocalDateTime createdAt) {
        Payment payment = Payment.builder()
                .invoiceId(invoiceId)
                .provider("UPI")
                .idempotencyKey(idempotencyKey)
                .amount(9.99)
                .currency("INR")
                .status(status)
                .providerPaymentId(providerPaymentId)
                .createdAt(createdAt)
                .updatedAt(createdAt)
                .build();
        return paymentRepository.save(payment);
    }

    @Test
    void findByInvoiceId_Found() {
        createPayment("INV-001", "key-001", PaymentStatus.SUCCESS, "upi_123", LocalDateTime.now());

        List<Payment> result = paymentRepository.findByInvoiceId("INV-001");

        assertFalse(result.isEmpty());
        assertEquals("INV-001", result.getFirst().getInvoiceId());
    }

    @Test
    void existsByInvoiceIdAndStatus_ReturnsTrueWhenMatched() {
        createPayment("INV-PAID", "key-002", PaymentStatus.SUCCESS, "upi_456", LocalDateTime.now());

        boolean exists = paymentRepository.existsByInvoiceIdAndStatus("INV-PAID", PaymentStatus.SUCCESS);

        assertTrue(exists);
    }

    @Test
    void findByStatusIn_ReturnsInitiatedAndProcessing() {
        createPayment("INV-A", "key-003", PaymentStatus.INITIATED, null, LocalDateTime.now());
        createPayment("INV-B", "key-004", PaymentStatus.PROCESSING, null, LocalDateTime.now());
        createPayment("INV-C", "key-005", PaymentStatus.SUCCESS, "upi_789", LocalDateTime.now());

        List<Payment> result = paymentRepository.findByStatusIn(
                List.of(PaymentStatus.INITIATED, PaymentStatus.PROCESSING));

        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(p ->
                p.getStatus() == PaymentStatus.INITIATED || p.getStatus() == PaymentStatus.PROCESSING));
    }

    @Test
    void findTopByInvoiceIdOrderByCreatedAtDesc_ReturnsLatest() {
        createPayment("INV-LATEST", "key-006", PaymentStatus.INITIATED, null, LocalDateTime.now().minusMinutes(2));
        createPayment("INV-LATEST", "key-007", PaymentStatus.SUCCESS, "upi_latest", LocalDateTime.now());

        Optional<Payment> latest = paymentRepository.findTopByInvoiceIdOrderByCreatedAtDesc("INV-LATEST");

        assertTrue(latest.isPresent());
        assertEquals("key-007", latest.get().getIdempotencyKey());
        assertEquals(PaymentStatus.SUCCESS, latest.get().getStatus());
    }

    @Test
    void saveAndFindById_Works() {
        Payment saved = createPayment("INV-SAVE", "key-008", PaymentStatus.SUCCESS, "upi_000", LocalDateTime.now());

        Optional<Payment> found = paymentRepository.findById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals(PaymentStatus.SUCCESS, found.get().getStatus());
    }
}