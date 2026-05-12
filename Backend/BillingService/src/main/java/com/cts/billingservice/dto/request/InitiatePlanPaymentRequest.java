package com.cts.billingservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiatePlanPaymentRequest {

    @NotNull(message = "Plan ID is required")
    private Long planId;

    @Pattern(regexp = "(?i)^(UPI|NETBANKING)$", message = "Provider must be UPI or NETBANKING")
    private String provider;

    @Pattern(regexp = "(?i)^(IMMEDIATE|AFTER_EXPIRY)$", message = "Activation mode must be IMMEDIATE or AFTER_EXPIRY")
    private String activationMode;
}
