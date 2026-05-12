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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {
    // injecting dependencies using constructor injectiorn
    private final PaymentRepository paymentRepo;
    private final PaymentAttemptRepository attemptRepo;
    private final ProviderSimulator providerSimulator;
    private final PaymentValidator validator;

    //main entry of payment processing
    public PaymentResponse charge(PaymentRequest request) {

        log.info("Payment request received for invoice {}", request.getInvoiceId());
        // for idempotency check
        Optional<PaymentAttempt> existing =
                attemptRepo.findByIdempotencyKey(request.getIdempotencyKey());

        //check if duplicate request then if yes then show previous request
        if (existing.isPresent()) {
            log.info("Duplicate request detected");
            return map(existing.get().getPayment());
        }

        //prevent duplicate SUCCESS
        if (paymentRepo.existsByInvoiceIdAndStatus(
                request.getInvoiceId(), PaymentStatus.SUCCESS)) {

            throw new DuplicatePaymentException("Invoice already paid");
        }

        String provider = request.getProvider();
        if (provider != null) {
            provider = provider.trim().toUpperCase(Locale.ROOT); // locale.root means language independent
        }

        //create payment
        Payment payment = Payment.builder() //using builder pattern
                .invoiceId(request.getInvoiceId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .provider(provider)
                .status(PaymentStatus.INITIATED)
                .idempotencyKey(request.getIdempotencyKey())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build(); // adding keyfields and build it

        //validation of payment
        validator.validateBasic(payment);
        // if validation done correctly then save payment
        paymentRepo.save(payment);

        //save payment attempt as INITIATED and for idempotency
        PaymentAttempt attempt = PaymentAttempt.builder()
                .payment(payment)
                .idempotencyKey(request.getIdempotencyKey())
                .status(PaymentStatus.INITIATED) // same as payment one
                .createdAt(LocalDateTime.now())
                .build();

        attemptRepo.save(attempt);

        // provider call run in bg via @Async and return respones from main thread later
        // now we are returning response immediately but status update later via async job
        providerSimulator.processAsync(payment.getId());

        return map(payment); // returning the initiated response
    }

    // GET by ID
    public Payment getById(Long id) {
        return paymentRepo.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found"));
    }

    // GET by Invoice
    public List<Payment> getByInvoiceId(String invoiceId) {
        return paymentRepo.findByInvoiceId(invoiceId);
    }

    // GET most recent payment by invoiceId
    public Payment getLatestByInvoiceId(String invoiceId) {
        return paymentRepo
                .findTopByInvoiceIdOrderByCreatedAtDesc(invoiceId)
                .orElseThrow(() -> new PaymentNotFoundException("No payment found for invoice"));
    }

    // GET by Status (for reconciliation)
    public List<Payment> getByStatus(PaymentStatus status) {
        return paymentRepo.findByStatus(status);
    }

    // Mapper used for hiding the internal details of Payment entity
    private PaymentResponse map(Payment p) {
        String message = getMessage(p.getStatus());

        return PaymentResponse.builder()
                .paymentId(p.getId())
                .providerPaymentId(p.getProviderPaymentId())
                .status(p.getStatus().name()) // converting the enum to string
                .message(message)
                .build();
    }

    // centralized messaging and messages guide client behaviour
    private String getMessage(PaymentStatus status) {
        return switch (status) {
            case INITIATED -> "Payment initiated. Processing will start shortly. Check status by calling GET /payments/{id}";
            case PROCESSING -> "Payment is being processed. Please wait...";
            case SUCCESS -> "Payment completed successfully!";
            case FAILED -> "Payment failed. Please try again.";
        };
    }
}