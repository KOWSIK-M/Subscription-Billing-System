package com.cts.subscriptionservice.dto.request;

import lombok.Data;
import java.time.LocalDate;

@Data
public class SubscriptionRequest {
    private long userId;
    private long planId;
    private LocalDate startDate;
}
