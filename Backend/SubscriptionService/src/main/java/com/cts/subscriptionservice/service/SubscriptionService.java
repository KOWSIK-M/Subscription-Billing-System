package com.cts.subscriptionservice.service;

import com.cts.subscriptionservice.dto.request.SubscribeRequest;
import com.cts.subscriptionservice.dto.response.SubscribeResponse;
import com.cts.subscriptionservice.model.Subscription;

import java.util.List;

public interface SubscriptionService {
    SubscribeResponse subscribe(Long userId, SubscribeRequest req);
    Subscription getSubscription(Long id);
    List<Subscription> getSubscriptionsByUser(Long userId);
    Subscription cancelSubscription(Long id, Long userId);
    Subscription cancelSubscriptionAsAdmin(Long id);
    List<Subscription> getSubscriptionsDueToday();
    Subscription renewSubscription(Long id);
}
