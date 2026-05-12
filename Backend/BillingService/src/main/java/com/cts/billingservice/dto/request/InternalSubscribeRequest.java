package com.cts.billingservice.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalSubscribeRequest {
    private Long userId;
    private Long planId;
    private String activationMode;
}
