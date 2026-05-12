package com.cts.notification.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.Map;

@Data
public class NotificationRequestDTO {

    @Email
    @NotBlank
    private String recipientEmail;

    // e.g. "INVOICE_CREATED", "PAYMENT_SUCCESS", "PAYMENT_FAILED"
    @NotBlank
    private String templateName;

    // Key-value pairs for placeholder replacement
    // Example: {"userName":"Alice","invoiceId":"INV-001"}
    private Map<String, String> placeholders;
}