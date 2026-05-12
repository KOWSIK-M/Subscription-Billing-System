package com.cts.billingservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ManualBillingTriggerRequest {

    @NotNull(message = "Subscription ID is required")
    private Long subscriptionId;

    @Pattern(regexp = "(?i)^(UPI|NETBANKING)$", message = "Provider must be UPI or NETBANKING")
    private String provider;
}