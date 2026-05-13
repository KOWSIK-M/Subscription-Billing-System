package com.cts.notification.client;

import com.cts.notification.client.fallback.AuthServiceFallback;
import com.cts.notification.dto.response.SubscriberResponse;
import com.cts.notification.dto.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "AUTH-SERVICE", fallback = AuthServiceFallback.class)
public interface AuthServiceClient {

    @GetMapping("/subscribers/internal/{userId}")
    SubscriberResponse getSubscriber(@PathVariable("userId") Long userId);

    @GetMapping("/internal/users/{userId}")
    UserResponse getUserById(@PathVariable("userId") Long userId);
}