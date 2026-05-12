package com.cts.billingservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Returned by GET /api/v1/invoice/{invoiceNumber}/status — matches PaymentStatusResponse shape on the frontend. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceStatusResponse {
    private String status;   // PROCESSING | SUCCESS | FAILED
    private String message;
}
