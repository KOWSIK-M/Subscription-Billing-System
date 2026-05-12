package com.sbs.payment_service.service;

import com.sbs.payment_service.dto.PaymentRequest;
import com.sbs.payment_service.dto.PaymentResponse;
import com.sbs.payment_service.exception.DuplicatePaymentException;
import com.sbs.payment_service.exception.PaymentNotFoundException;
import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.PaymentAttempt;
import com.sbs.payment_service.model.enums.PaymentStatus;
import com.sbs.payment_service.repository.PaymentAttemptRepository;
import com.sbs.payment_service.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepo;

    @Mock
    private PaymentAttemptRepository attemptRepo;

    @Mock
    private ProviderSimulator providerSimulator;

    @Mock
    private PaymentValidator validator;

    @InjectMocks
    private PaymentService paymentService;

    private PaymentRequest request;
    private Payment payment;

    @BeforeEach
    void setUp() {
        request = new PaymentRequest();
        request.setInvoiceId("INV-001");
        request.setAmount(99.0);
        request.setCurrency("INR");
        request.setIdempotencyKey("test-key-001");
        request.setProvider("UPI");

        payment = Payment.builder()
                .id(1L)
                .invoiceId("INV-001")
                .amount(99.0)
                .currency("INR")
                .idempotencyKey("test-key-001")
                .status(PaymentStatus.INITIATED)
                .provider("UPI")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void charge_Success_ReturnsInitiatedAndStartsAsync() {
        when(attemptRepo.findByIdempotencyKey("test-key-001")).thenReturn(Optional.empty());
        when(paymentRepo.existsByInvoiceIdAndStatus("INV-001", PaymentStatus.SUCCESS)).thenReturn(false);
        when(paymentRepo.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentResponse response = paymentService.charge(request);

        assertNotNull(response);
        assertEquals("INITIATED", response.getStatus());
        assertTrue(response.getMessage().contains("Payment initiated"));

        verify(validator, times(1)).validateBasic(any(Payment.class));
        verify(paymentRepo, times(1)).save(any(Payment.class));
        verify(attemptRepo, times(1)).save(any(PaymentAttempt.class));
        verify(providerSimulator, times(1)).processAsync(1L);
    }

    @Test
    void charge_DuplicateIdempotency_ReturnsExistingPayment() {
        PaymentAttempt existingAttempt = PaymentAttempt.builder()
                .payment(Payment.builder()
                        .id(99L)
                        .status(PaymentStatus.SUCCESS)
                        .providerPaymentId("UPI_ok_1")
                        .build())
                .idempotencyKey("test-key-001")
                .status(PaymentStatus.SUCCESS)
                .createdAt(LocalDateTime.now())
                .build();

        when(attemptRepo.findByIdempotencyKey("test-key-001")).thenReturn(Optional.of(existingAttempt));

        PaymentResponse response = paymentService.charge(request);

        assertEquals("SUCCESS", response.getStatus());
        assertEquals("UPI_ok_1", response.getProviderPaymentId());
        verify(providerSimulator, never()).processAsync(any(Long.class));
    }

    @Test
    void charge_WhenInvoiceAlreadyPaid_ThrowsDuplicatePaymentException() {
        when(attemptRepo.findByIdempotencyKey("test-key-001")).thenReturn(Optional.empty());
        when(paymentRepo.existsByInvoiceIdAndStatus("INV-001", PaymentStatus.SUCCESS)).thenReturn(true);

        assertThrows(DuplicatePaymentException.class, () -> paymentService.charge(request));

        verify(paymentRepo, never()).save(any(Payment.class));
        verify(providerSimulator, never()).processAsync(any(Long.class));
    }

    @Test
    void getById_Found_ReturnsPayment() {
        when(paymentRepo.findById(1L)).thenReturn(Optional.of(payment));

        Payment result = paymentService.getById(1L);

        assertEquals(1L, result.getId());
        assertEquals(PaymentStatus.INITIATED, result.getStatus());
    }

    @Test
    void getById_NotFound_ThrowsException() {
        when(paymentRepo.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.getById(999L));
    }

    @Test
    void getByInvoiceId_ReturnsList() {
        when(paymentRepo.findByInvoiceId("INV-001")).thenReturn(List.of(payment));

        assertEquals(1, paymentService.getByInvoiceId("INV-001").size());
    }

    @Test
    void getLatestByInvoiceId_NotFound_ThrowsException() {
        when(paymentRepo.findTopByInvoiceIdOrderByCreatedAtDesc("INV-404")).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.getLatestByInvoiceId("INV-404"));
    }
}