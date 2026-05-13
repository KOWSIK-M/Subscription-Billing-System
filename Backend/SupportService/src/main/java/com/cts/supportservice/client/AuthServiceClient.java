package com.cts.supportservice.client;

import com.cts.supportservice.client.fallback.AuthServiceFallback;
import com.cts.supportservice.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "AUTH-SERVICE", fallback = AuthServiceFallback.class)
public interface AuthServiceClient {

    @GetMapping("/internal/users/{userId}")
    UserResponse getUserById(@PathVariable Long userId);
}
