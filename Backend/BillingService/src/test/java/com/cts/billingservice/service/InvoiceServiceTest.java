package com.cts.billingservice.service;

import com.cts.billingservice.dto.response.SubscriptionResponse;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.repository.AuditLogRepository;
import com.cts.billingservice.repository.InvoiceRepository;
import com.cts.billingservice.util.InvoiceNumberGenerator;
import com.cts.billingservice.util.TaxCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock InvoiceRepository invoiceRepository;
    @Mock AuditLogRepository auditLogRepository;
    @Mock InvoiceNumberGenerator invoiceNumberGenerator;
    @Mock TaxCalculator taxCalculator;

    @InjectMocks InvoiceService invoiceService;

    private SubscriptionResponse subscription;

    @BeforeEach
    void setUp() {
        SubscriptionResponse.PlanDto plan = SubscriptionResponse.PlanDto.builder()
                .id(2L)
                .name("Basic")
                .price(new BigDecimal("49.99"))
                .billingCycle("MONTHLY")
                .active(true)
                .build();

        subscription = SubscriptionResponse.builder()
                .id(1L)
                .userId(101L)
                .plan(plan)
                .status("ACTIVE")
                .build();
    }
    @Test
    void whenCreateInvoice_thenInvoiceSavedWithCorrectAmount() {
        when(invoiceNumberGenerator.generate()).thenReturn("INV-2026-00001");
        when(taxCalculator.calculateTax(any())).thenReturn(new BigDecimal("9.00"));
        when(taxCalculator.calculateTotal(any())).thenReturn(new BigDecimal("58.99"));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(i -> {
            Invoice inv = i.getArgument(0);
            inv.setId(1L);
            return inv;
        });

        Invoice result = invoiceService.createInvoice(subscription);

        assertThat(result.getInvoiceNumber()).isEqualTo("INV-2026-00001");
        assertThat(result.getAmount()).isEqualByComparingTo("58.99");
        assertThat(result.getStatus()).isEqualTo(Invoice.InvoiceStatus.PENDING);
        assertThat(result.getLineItems()).hasSize(2);

        verify(invoiceRepository).save(any(Invoice.class));
        verify(auditLogRepository).save(any());
    }

    @Test
    void whenMarkAsPaid_thenStatusUpdatedToPaid() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-2026-00001")
                .status(Invoice.InvoiceStatus.PENDING)
                .build();

        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any())).thenReturn(invoice);

        invoiceService.markAsPaid(1L);

        assertThat(invoice.getStatus()).isEqualTo(Invoice.InvoiceStatus.PAID);
        verify(auditLogRepository).save(any());
    }

    @Test
    void whenMarkAsFailed_thenStatusUpdatedToFailed() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-2026-00001")
                .status(Invoice.InvoiceStatus.PENDING)
                .build();

        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any())).thenReturn(invoice);

        invoiceService.markAsFailed(1L);

        assertThat(invoice.getStatus()).isEqualTo(Invoice.InvoiceStatus.FAILED);
        verify(auditLogRepository).save(any());
    }
}

