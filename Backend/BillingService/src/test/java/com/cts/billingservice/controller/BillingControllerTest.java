package com.cts.billingservice.controller;

import com.cts.billingservice.dto.request.ManualBillingTriggerRequest;
import com.cts.billingservice.dto.request.PaymentChargeRequest;
import com.cts.billingservice.dto.response.InvoiceResponse;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.service.BillingSchedulerService;
import com.cts.billingservice.service.InvoiceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingControllerTest {

    @Mock
    InvoiceService invoiceService;

    @Mock
    BillingSchedulerService billingSchedulerService;

    @InjectMocks
    BillingController billingController;

    @Test
    void whenGetInvoiceById_withAdminRole_thenReturnInvoice() {
        InvoiceResponse resp = InvoiceResponse.builder()
                .id(1L)
                .invoiceNumber("INV-2026-00001")
                .amount(new BigDecimal("58.99"))
                .currency("USD")
                .status(Invoice.InvoiceStatus.PENDING)
                .build();

        when(invoiceService.getInvoiceById(1L)).thenReturn(resp);

        var result = billingController.getInvoiceById("ADMIN", 1L);

        assertThat(result.getStatusCode().value()).isEqualTo(200);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().getInvoiceNumber()).isEqualTo("INV-2026-00001");
        assertThat(result.getBody().getAmount()).isEqualByComparingTo("58.99");
    }

    @Test
    void whenGetInvoiceById_withoutAdminRole_thenReturn403() {
        var result = billingController.getInvoiceById("SUBSCRIBER", 1L);

        assertThat(result.getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void whenGetInvoicesByUser_thenReturnList() {
        InvoiceResponse resp = InvoiceResponse.builder()
                .id(1L)
                .userId(101L)
                .invoiceNumber("INV-2026-00001")
                .amount(new BigDecimal("58.99"))
                .status(Invoice.InvoiceStatus.PAID)
                .build();

        when(invoiceService.getInvoicesByUser(101L)).thenReturn(List.of(resp));

        var result = billingController.getMyInvoices(101L);

        assertThat(result.getStatusCode().value()).isEqualTo(200);
        assertThat(result.getBody()).hasSize(1);
        assertThat(result.getBody().get(0).getInvoiceNumber())
                .isEqualTo("INV-2026-00001");
    }

    @Test
    void whenTriggerBilling_thenReturn202() {
        ManualBillingTriggerRequest request = ManualBillingTriggerRequest.builder()
                .subscriptionId(1L)
                .build();

        PaymentChargeRequest paymentPayload = PaymentChargeRequest.builder()
                .invoiceId(10L)
                .userId(101L)
                .amount(new BigDecimal("58.99"))
                .currency("USD")
                .idempotencyKey("idem-123")
                .provider("UPI")
                .build();

        when(billingSchedulerService.processBillingForSubscription(anyLong(), nullable(String.class))).thenReturn(paymentPayload);

        var result = billingController.triggerBilling("ADMIN",request);

        assertThat(result.getStatusCode().value()).isEqualTo(202);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().isSuccess()).isTrue();
        assertThat(result.getBody().getPaymentRequest()).isNotNull();
        assertThat(result.getBody().getPaymentRequest().getProvider()).isEqualTo("UPI");
    }

    @Test
    void whenTriggerBilling_withSubscriberRole_thenReturn202() {
        ManualBillingTriggerRequest request = ManualBillingTriggerRequest.builder()
                .subscriptionId(1L)
                .build();

        PaymentChargeRequest paymentPayload = PaymentChargeRequest.builder()
                .invoiceId(10L)
                .userId(101L)
                .amount(new BigDecimal("58.99"))
                .currency("USD")
                .idempotencyKey("idem-123")
                .provider("UPI")
                .build();

        when(billingSchedulerService.processBillingForSubscription(anyLong(), nullable(String.class))).thenReturn(paymentPayload);

        var result = billingController.triggerBilling("SUBSCRIBER", request);

        assertThat(result.getStatusCode().value()).isEqualTo(202);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().isSuccess()).isTrue();
    }

    @Test
    void whenTriggerBilling_withoutAllowedRole_thenReturn403() {
        ManualBillingTriggerRequest request = ManualBillingTriggerRequest.builder()
                .subscriptionId(1L)
                .build();

        var result = billingController.triggerBilling("SUPPORT", request);

        assertThat(result.getStatusCode().value()).isEqualTo(403);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().isSuccess()).isFalse();
    }
}