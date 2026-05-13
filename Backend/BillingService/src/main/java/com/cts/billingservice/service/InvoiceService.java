package com.cts.billingservice.service;

import com.cts.billingservice.dto.response.InvoiceResponse;
import com.cts.billingservice.dto.response.SubscriptionResponse;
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
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final AuditLogRepository auditLogRepository;
    private final InvoiceNumberGenerator invoiceNumberGenerator;
    private final TaxCalculator taxCalculator;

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

        return saved;
    }

    @Transactional
    public void markAsPaid(Long invoiceId) {
        Invoice invoice = getEntityById(invoiceId);
        invoice.setStatus(Invoice.InvoiceStatus.PAID);
        invoiceRepository.save(invoice);
        log.info("Invoice {} marked PAID", invoice.getInvoiceNumber());
        audit("INVOICE", invoiceId, "PAID", "Payment successful");
    }

    @Transactional
    public void markAsFailed(Long invoiceId) {
        Invoice invoice = getEntityById(invoiceId);
        invoice.setStatus(Invoice.InvoiceStatus.FAILED);
        invoiceRepository.save(invoice);
        log.warn("Invoice {} marked FAILED", invoice.getInvoiceNumber());
        audit("INVOICE", invoiceId, "FAILED", "Payment failed");
    }

    @Transactional
    public void updateFromPaymentCallback(PaymentFinalStatusCallbackRequest request) {
        // invoiceId in callback is the invoice NUMBER (e.g. "INV-2026-00004"), not the DB id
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

    private Invoice getEntityById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException(id));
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