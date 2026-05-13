package com.cts.billingservice.client.fallback;

import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.request.InternalSubscribeRequest;
import com.cts.billingservice.dto.response.PlanResponse;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class SubscriptionServiceFallback implements SubscriptionServiceClient {

    @Override
    public SubscriptionResponse getSubscriptionById(Long id) {
        log.warn("Subscription Service unavailable — fallback for subscriptionId: {}", id);
        return null;
    }

    @Override
    public List<SubscriptionResponse> getSubscriptionsDueToday() {
        log.warn("Subscription Service unavailable — fallback for due-today");
        return Collections.emptyList();
    }

    @Override
    public PlanResponse getPlanById(Long id) {
        log.warn("Subscription Service unavailable — fallback for planId: {}", id);
        return null;
    }

    @Override
    public void internalSubscribe(InternalSubscribeRequest request) {
        log.error("Subscription Service unavailable — failed to create subscription for userId={}, planId={}",
                request.getUserId(), request.getPlanId());
    }

    @Override
    public void renewSubscription(Long id) {
        log.error("Subscription Service unavailable — failed to advance nextBillingDate for subscriptionId={}. " +
                "Manual intervention required.", id);
    }
}
