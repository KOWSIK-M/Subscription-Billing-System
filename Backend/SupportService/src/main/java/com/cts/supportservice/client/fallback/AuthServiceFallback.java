package com.cts.supportservice.client.fallback;

import com.cts.supportservice.client.AuthServiceClient;
import com.cts.supportservice.dto.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class AuthServiceFallback implements AuthServiceClient {

    @Override
    public UserResponse getUserById(Long userId) {
        log.warn("AuthService unavailable — cannot fetch email for userId {}", userId);
        return null;
    }

    @Override
    public List<UserResponse> getSupportAgents() {
        log.warn("AuthService unavailable — cannot fetch support agents; ticket will remain OPEN");
        return Collections.emptyList();
    }
}
