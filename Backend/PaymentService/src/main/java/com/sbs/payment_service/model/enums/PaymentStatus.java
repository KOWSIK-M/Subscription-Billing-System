package com.sbs.payment_service.model.enums;

public enum PaymentStatus {
    INITIATED,      // Payment request created, waiting to be processed
    PROCESSING,     // Payment is being processed by provider simulator
    SUCCESS,        // Payment completed successfully
    FAILED          // Payment failed
}
