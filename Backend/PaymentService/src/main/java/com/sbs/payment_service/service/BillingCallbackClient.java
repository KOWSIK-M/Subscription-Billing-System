package com.sbs.payment_service.service;

import com.sbs.payment_service.dto.BillingPaymentStatusCallbackRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
// using RestTemplate because it gives us more control over complex headers and security
import org.springframework.web.client.RestTemplate; // simple http client

@Component
@Slf4j
public class BillingCallbackClient {

    // Billing service endpoint where sending status
    private static final String BILLING_CALLBACK_URL = "http://localhost:2003/api/v1/payment-status";

    // Simple, blocking  enoguh for low volume callbacks
    private final RestTemplate restTemplate = new RestTemplate();

    public void sendFinalStatus(BillingPaymentStatusCallbackRequest request) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON); // sending in json format

            HttpEntity<BillingPaymentStatusCallbackRequest> entity = new HttpEntity<>(request, headers);
            //POST this JSON payload to billing endpoint
            restTemplate.postForEntity(BILLING_CALLBACK_URL, entity, Void.class); //void means dont care about response

            log.info("Callback sent to Billing for invoiceId={}, paymentId={}, status={}",
                    request.getInvoiceId(), request.getPaymentId(), request.getStatus());
        } catch (Exception ex) {
            log.error("Failed to send payment callback to BillingService for paymentId={}: {}",
                    request.getPaymentId(), ex.getMessage());
        }
    }
}
