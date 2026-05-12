package com.cts.subscriptionservice.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlanRequest {
    private String name;
    private double price;
    private String billingCycle;
    private String category;
    private String tier;
    private String speed;
    private String data;
    private String maxDevices;
    private boolean ottSupport;
}
