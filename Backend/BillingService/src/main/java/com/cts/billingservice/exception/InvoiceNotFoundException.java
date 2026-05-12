package com.cts.billingservice.exception;

public class InvoiceNotFoundException extends RuntimeException {
    public InvoiceNotFoundException(Long id) {
        super("Invoice not found with ID: " + id);
    }
    public InvoiceNotFoundException(String message) {
        super(message);
    }
}