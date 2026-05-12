/*package com.cts.billingservice.service;

import com.cts.billingservice.client.SubscriptionClient;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import com.cts.billingservice.entity.BillingCycle;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.repository.BillingCycleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingSchedulerServiceTest {

    @Mock SubscriptionClient subscriptionClient;
    @Mock InvoiceService invoiceService;
    @Mock PaymentOrchestrator paymentOrchestrator;
    @Mock BillingCycleRepository billingCycleRepository;

    @InjectMocks BillingSchedulerService billingSchedulerService;

    @Test
    void whenProcessBilling_thenCycleCompletedSuccessfully() {
        SubscriptionResponse sub = SubscriptionResponse.builder()
                .id(1L).userId(101L).planName("Basic")
                .planPrice(new BigDecimal("49.99")).billingCycle("MONTHLY")
                .build();

        Invoice invoice = Invoice.builder()
                .id(10L)
                .invoiceNumber("INV-2026-00001")
                .amount(new BigDecimal("58.99"))
                .build();

        when(billingCycleRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(subscriptionClient.getSubscriptionById(1L)).thenReturn(sub);
        when(invoiceService.createInvoice(sub)).thenReturn(invoice);

        billingSchedulerService.processBillingForSubscription(1L);

        verify(subscriptionClient).getSubscriptionById(1L);
        verify(invoiceService).createInvoice(sub);
        verify(paymentOrchestrator).initiatePayment(invoice);
        verify(billingCycleRepository, times(2)).save(any(BillingCycle.class));
    }

    @Test
    void whenSubscriptionClientFails_thenCycleMarkedFailed() {
        when(billingCycleRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(subscriptionClient.getSubscriptionById(1L))
                .thenThrow(new RuntimeException("Service down"));

        billingSchedulerService.processBillingForSubscription(1L);

        verify(paymentOrchestrator, never()).initiatePayment(any());
        verify(billingCycleRepository, times(2)).save(any(BillingCycle.class));
    }
}
*/

package com.cts.billingservice.service;

import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import com.cts.billingservice.entity.BillingCycle;
import com.cts.billingservice.entity.Invoice;
import com.cts.billingservice.repository.BillingCycleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingSchedulerServiceTest {

    @Mock SubscriptionServiceClient subscriptionClient;
    @Mock InvoiceService invoiceService;
    @Mock PaymentOrchestrator paymentOrchestrator;
    @Mock BillingCycleRepository billingCycleRepository;

    @InjectMocks BillingSchedulerService billingSchedulerService;

    @Test
    void whenProcessBilling_thenCycleCompletedSuccessfully() {
        SubscriptionResponse.PlanDto plan = SubscriptionResponse.PlanDto.builder()
                .id(2L)
                .name("Basic")
                .price(new BigDecimal("49.99"))
                .billingCycle("MONTHLY")
                .active(true)
                .build();

        SubscriptionResponse sub = SubscriptionResponse.builder()
                .id(1L)
                .userId(101L)
                .plan(plan)
                .status("ACTIVE")
                .build();


        Invoice invoice = Invoice.builder()
                .id(10L)
                .invoiceNumber("INV-2026-00001")
                .amount(new BigDecimal("58.99"))
                .build();

        when(billingCycleRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(subscriptionClient.getSubscriptionById(1L)).thenReturn(sub);
        when(invoiceService.createInvoice(sub)).thenReturn(invoice);

        billingSchedulerService.processBillingForSubscription(1L);

        verify(subscriptionClient).getSubscriptionById(1L);
        verify(invoiceService).createInvoice(sub);
        verify(paymentOrchestrator).initiatePayment(invoice);
        verify(billingCycleRepository, times(2)).save(any(BillingCycle.class));
    }

    @Test
    void whenSubscriptionClientFails_thenCycleMarkedFailed() {
        when(billingCycleRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(subscriptionClient.getSubscriptionById(1L))
                .thenThrow(new RuntimeException("Service down"));

        billingSchedulerService.processBillingForSubscription(1L);

        verify(paymentOrchestrator, never()).initiatePayment(any());
        verify(billingCycleRepository, times(2)).save(any(BillingCycle.class));
    }
}

