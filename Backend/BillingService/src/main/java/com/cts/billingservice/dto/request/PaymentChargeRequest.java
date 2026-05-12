package com.cts.billingservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentChargeRequest {

    @NotBlank
    private String invoiceId;

    @NotNull
    private Long userId;

    @NotNull
    private BigDecimal amount;

    @NotBlank
    private String currency;

    @NotBlank
    private String idempotencyKey;

    @NotBlank
    @Pattern(regexp = "(?i)^(UPI|NETBANKING)$", message = "Provider must be UPI or NETBANKING")
    private String provider;
}
