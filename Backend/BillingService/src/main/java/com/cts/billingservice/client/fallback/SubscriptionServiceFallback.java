package com.cts.billingservice.client.fallback;

import com.cts.billingservice.client.SubscriptionServiceClient;
import com.cts.billingservice.dto.request.InternalSubscribeRequest;
import com.cts.billingservice.dto.request.SubscriptionStatusUpdateRequest;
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
        return null;  // caller handles null
    }

    @Override
    public List<SubscriptionResponse> getSubscriptionsDueToday() {
        log.warn("Subscription Service unavailable — fallback for due-today");
        return Collections.emptyList();  // skip billing cycle, no crash
    }

    @Override
    public void updateStatus(SubscriptionStatusUpdateRequest request) {
        log.error("Subscription Service unavailable — failed to update status for subscriptionId={}, status={}. " +
                        "Manual intervention may be required.",
                request.getSubscriptionId(), request.getStatus());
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
}
