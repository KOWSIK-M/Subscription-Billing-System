package com.sbs.payment_service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sbs.payment_service.dto.PaymentRequest;
import com.sbs.payment_service.dto.PaymentResponse;
import com.sbs.payment_service.exception.GlobalExceptionHandler;
import com.sbs.payment_service.model.Payment;
import com.sbs.payment_service.model.enums.PaymentStatus;
import com.sbs.payment_service.service.PaymentService;
import com.sbs.payment_service.service.PaymentWebhookService;
import com.sbs.payment_service.service.ReconciliationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
@ActiveProfiles("test")
@Import(GlobalExceptionHandler.class)// Focuses only on the Web layer
public class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private PaymentWebhookService webhookService;

    @MockitoBean
    private ReconciliationService reconciliationService;

    @Autowired
    private ObjectMapper objectMapper;

    private PaymentRequest request;
    private PaymentResponse response;
    private Payment payment;

    @BeforeEach
    void setUp() {
        request = new PaymentRequest();
        request.setInvoiceId("INV-001");
        request.setAmount(9.99);
        request.setCurrency("INR");
        request.setIdempotencyKey("test-key-001");
        request.setProvider("UPI");

        response = PaymentResponse.builder()
                .paymentId(1L)
                .providerPaymentId("UPI_abcd1234")
                .status("INITIATED")
                .message("Payment initiated")
                .build();

        payment = Payment.builder()
                .id(1L)
                .invoiceId("INV-001")
                .provider("UPI")
                .amount(9.99)
                .currency("INR")
                .idempotencyKey("test-key-001")
                .status(PaymentStatus.SUCCESS)
                .providerPaymentId("UPI_abcd1234")
                .build();
    }

    @Test
    void charge_ReturnsOk() throws Exception {
        when(paymentService.charge(any(PaymentRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/payments/charge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INITIATED"))
                .andExpect(jsonPath("$.providerPaymentId").value("UPI_abcd1234"));
    }


    @Test
    void webhook_ReturnsOk() throws Exception {
        doNothing().when(webhookService).handleWebhook(any(), any(), any());

        mockMvc.perform(post("/payments/webhook")
                        .param("paymentId", "1")
                        .param("providerPaymentId", "UPI_abcd1234")
                        .param("status", "PROCESSING"))
                .andExpect(status().isOk())
                .andExpect(content().string("Webhook processed"));
    }

    @Test
    void getById_ReturnsOk() throws Exception {
        when(paymentService.getById(1L)).thenReturn(payment);

        mockMvc.perform(get("/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void reconcile_ReturnsOk() throws Exception {
        doNothing().when(reconciliationService).reconcile();

        mockMvc.perform(post("/payments/reconcile"))
                .andExpect(status().isOk())
                .andExpect(content().string("Reconciliation triggered"));
    }
}