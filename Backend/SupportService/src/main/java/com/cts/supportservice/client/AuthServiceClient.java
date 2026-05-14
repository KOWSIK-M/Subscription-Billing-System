package com.cts.supportservice.client;

import com.cts.supportservice.client.fallback.AuthServiceFallback;
import com.cts.supportservice.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "AUTH-SERVICE", fallback = AuthServiceFallback.class)
public interface AuthServiceClient {

    /** Fetch a single user by ID — used when sending email notifications. */
    @GetMapping("/internal/users/{userId}")
    UserResponse getUserById(@PathVariable Long userId);

    /**
     * Returns every user that holds the SUPPORT role.
     * Used during ticket creation to auto-assign to the least-busy agent.
     */
    @GetMapping("/internal/users/support-agents")
    List<UserResponse> getSupportAgents();
}
