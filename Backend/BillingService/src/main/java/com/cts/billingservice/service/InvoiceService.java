package com.cts.billingservice.service;

import com.cts.billingservice.client.AuthServiceClient;
import com.cts.billingservice.client.NotificationServiceClient;
import com.cts.billingservice.dto.request.NotificationRequest;
import com.cts.billingservice.dto.response.InvoiceResponse;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import com.cts.billingservice.dto.response.UserResponse;
import com.cts.billingservice.dto.request.PaymentFinalStatusCallbackRequest;
import com.cts.billingservice.entity.AuditLog;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.entity.InvoiceLineItem;
import com.cts.billingservice.exception.InvoiceNotFoundException;
import com.cts.billingservice.repository.AuditLogRepository;
import com.cts.billingservice.repository.InvoiceRepository;
import com.cts.billingservice.util.InvoiceNumberGenerator;
import com.cts.billingservice.util.TaxCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final AuditLogRepository auditLogRepository;
    private final InvoiceNumberGenerator invoiceNumberGenerator;
    private final TaxCalculator taxCalculator;
    private final NotificationServiceClient notificationServiceClient;
    private final AuthServiceClient authServiceClient;

    @Transactional
    public Invoice createInvoice(SubscriptionResponse subscription) {
        BigDecimal base  = subscription.getPlan().getPrice();
        BigDecimal tax   = taxCalculator.calculateTax(base);
        BigDecimal total = taxCalculator.calculateTotal(base);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumberGenerator.generate())
                .subscriptionId(subscription.getId())
                .userId(subscription.getUserId())
                .amount(total)
                .currency("INR")
                .dueDate(LocalDate.now().plusDays(7))
                .build();

        InvoiceLineItem planItem = InvoiceLineItem.builder()
                .invoice(invoice)
                .description(subscription.getPlan().getName()
                        + " (" + subscription.getPlan().getBillingCycle() + ")")
                .amount(base)
                .build();

        InvoiceLineItem taxItem = InvoiceLineItem.builder()
                .invoice(invoice)
                .description("GST (18%)")
                .amount(tax)
                .build();

        invoice.getLineItems().add(planItem);
        invoice.getLineItems().add(taxItem);

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Invoice {} created for subscription {}",
                saved.getInvoiceNumber(), subscription.getId());

        audit("INVOICE", saved.getId(), "CREATED",
                "Invoice created for userId " + subscription.getUserId());

        // Notify user — fire-and-forget so invoice creation is never delayed
        final Long userId        = saved.getUserId();
        final String invoiceNum  = saved.getInvoiceNumber();
        final String currency    = saved.getCurrency();
        final String amount      = saved.getAmount().toPlainString();
        final String dueDate     = saved.getDueDate() != null ? saved.getDueDate().toString() : "N/A";

        sendNotificationAsync(userId, "INVOICE_CREATED", Map.of(
                "invoiceNumber", invoiceNum,
                "currency",      currency,
                "amount",        amount,
                "dueDate",       dueDate
        ));

        return saved;
    }

    @Transactional
    public void markAsPaid(Long invoiceId) {
        Invoice invoice = getEntityById(invoiceId);
        invoice.setStatus(Invoice.InvoiceStatus.PAID);
        invoiceRepository.save(invoice);
        log.info("Invoice {} marked PAID", invoice.getInvoiceNumber());
        audit("INVOICE", invoiceId, "PAID", "Payment successful");

        sendNotificationAsync(invoice.getUserId(), "PAYMENT_SUCCESS", Map.of(
                "invoiceNumber", invoice.getInvoiceNumber(),
                "currency",      invoice.getCurrency(),
                "amount",        invoice.getAmount().toPlainString()
        ));
    }

    @Transactional
    public void markAsFailed(Long invoiceId) {
        Invoice invoice = getEntityById(invoiceId);
        invoice.setStatus(Invoice.InvoiceStatus.FAILED);
        invoiceRepository.save(invoice);
        log.warn("Invoice {} marked FAILED", invoice.getInvoiceNumber());
        audit("INVOICE", invoiceId, "FAILED", "Payment failed");

        sendNotificationAsync(invoice.getUserId(), "PAYMENT_FAILED", Map.of(
                "invoiceNumber", invoice.getInvoiceNumber(),
                "currency",      invoice.getCurrency(),
                "amount",        invoice.getAmount().toPlainString()
        ));
    }

    @Transactional
    public void updateFromPaymentCallback(PaymentFinalStatusCallbackRequest request) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(request.getInvoiceId())
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Invoice not found for number: " + request.getInvoiceId()));

        Long invoiceId = invoice.getId();

        if ("SUCCESS".equalsIgnoreCase(request.getStatus())) {
            markAsPaid(invoiceId);
            return;
        }

        if ("FAILED".equalsIgnoreCase(request.getStatus())) {
            markAsFailed(invoiceId);
            return;
        }

        log.info("Ignoring non-final payment callback for invoiceId={}, paymentId={}, status={}",
                request.getInvoiceId(), request.getPaymentId(), request.getStatus());
    }

    public InvoiceResponse getInvoiceById(Long invoiceId) {
        return toResponse(getEntityById(invoiceId));
    }

    public List<InvoiceResponse> getInvoicesByUser(Long userId) {
        return invoiceRepository.findByUserId(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void updatePlanContext(Long invoiceId, Long planId, String activationMode) {
        Invoice inv = getEntityById(invoiceId);
        inv.setPlanId(planId);
        inv.setActivationMode(activationMode);
        invoiceRepository.save(inv);
    }

    public Invoice getInvoiceByNumber(String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumber(invoiceNumber).orElse(null);
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────

    private Invoice getEntityById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException(id));
    }

    /**
     * Resolves user email + firstName from AuthService then sends the given
     * notification template. Runs asynchronously so it never blocks billing
     * or payment flows.
     */
    private void sendNotificationAsync(Long userId, String templateName,
                                       Map<String, String> basePlaceholders) {
        CompletableFuture.runAsync(() -> {
            try {
                UserResponse user = authServiceClient.getUserById(userId);
                if (user == null || user.getEmail() == null) {
                    log.warn("sendNotification: no email for userId {} — {} dropped", userId, templateName);
                    return;
                }
                String firstName = (user.getFirstName() != null && !user.getFirstName().isBlank())
                        ? user.getFirstName() : user.getUsername();

                Map<String, String> placeholders = new HashMap<>(basePlaceholders);
                placeholders.put("firstName", firstName);

                notificationServiceClient.sendNotification(NotificationRequest.builder()
                        .recipientEmail(user.getEmail())
                        .templateName(templateName)
                        .placeholders(placeholders)
                        .build());

                log.info("Notification {} queued for userId {} ({})", templateName, userId, user.getEmail());
            } catch (Exception e) {
                log.warn("Notification {} failed for userId {}: {}", templateName, userId, e.getMessage());
            }
        });
    }

    private InvoiceResponse toResponse(Invoice inv) {
        List<InvoiceResponse.LineItemDto> items = inv.getLineItems().stream()
                .map(li -> InvoiceResponse.LineItemDto.builder()
                        .description(li.getDescription())
                        .amount(li.getAmount())
                        .build())
                .collect(Collectors.toList());

        return InvoiceResponse.builder()
                .id(inv.getId())
                .invoiceNumber(inv.getInvoiceNumber())
                .subscriptionId(inv.getSubscriptionId())
                .userId(inv.getUserId())
                .amount(inv.getAmount())
                .currency(inv.getCurrency())
                .status(inv.getStatus())
                .dueDate(inv.getDueDate())
                .createdAt(inv.getCreatedAt())
                .lineItems(items)
                .build();
    }

    private void audit(String type, Long id, String action, String details) {
        auditLogRepository.save(AuditLog.builder()
                .entityType(type)
                .entityId(id)
                .action(action)
                .details(details)
                .build());
    }
}
