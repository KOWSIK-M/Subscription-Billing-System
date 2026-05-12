/*package com.cts.billingservice.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionResponse {
    private Long id;
    private Long userId;
    private Long planId;
    private String planName;
    private BigDecimal planPrice;
    private String billingCycle;
    private String status;
    private LocalDate nextBillingDate;
}

 */


// Update

package com.cts.billingservice.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionResponse {

    private Long id;
    private Long userId;
    private PlanDto plan;
    private String status;
    private LocalDate startDate;
    private LocalDate nextBillingDate;
    private LocalDateTime createdAt;

    // Inner class matching the nested "plan" object in their response
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlanDto {
        private Long id;
        private String name;
        private BigDecimal price;
        private String billingCycle; // "MONTHLY" or "YEARLY"
        private String category;     // "HOME" etc.
        private String tier;         // "MEDIUM" etc.
        private boolean active;
    }
}
