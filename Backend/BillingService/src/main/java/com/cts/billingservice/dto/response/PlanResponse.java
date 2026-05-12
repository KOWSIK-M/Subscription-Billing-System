package com.cts.billingservice.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class PlanResponse {
    private Long id;
    private String name;
    private double price;
    private String billingCycle;
    private String category;
    private String tier;
    private boolean active;
}
