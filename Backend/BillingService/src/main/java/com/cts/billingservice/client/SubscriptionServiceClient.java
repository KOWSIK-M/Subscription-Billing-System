package com.cts.billingservice.client;

import com.cts.billingservice.client.fallback.SubscriptionServiceFallback;
import com.cts.billingservice.dto.request.InternalSubscribeRequest;
import com.cts.billingservice.dto.request.SubscriptionStatusUpdateRequest;
import com.cts.billingservice.dto.response.PlanResponse;
import com.cts.billingservice.dto.response.SubscriptionResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "SUBSCRIPTION-SERVICE", fallback = SubscriptionServiceFallback.class)
public interface SubscriptionServiceClient {

    @GetMapping("/subscriptions/internal/{id}")
    SubscriptionResponse getSubscriptionById(@PathVariable("id") Long id);

    @GetMapping("/subscriptions/internal/due-today")
    List<SubscriptionResponse> getSubscriptionsDueToday();

    @PostMapping("/subscriptions/internal/status")
    void updateStatus(@RequestBody SubscriptionStatusUpdateRequest request);

    @GetMapping("/plans/{id}")
    PlanResponse getPlanById(@PathVariable("id") Long id);

    @PostMapping("/subscriptions/internal/subscribe")
    void internalSubscribe(@RequestBody InternalSubscribeRequest request);
}