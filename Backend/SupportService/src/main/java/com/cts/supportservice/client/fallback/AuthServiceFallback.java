package com.cts.supportservice.client.fallback;

import com.cts.supportservice.client.AuthServiceClient;
import com.cts.supportservice.dto.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AuthServiceFallback implements AuthServiceClient {

    @Override
    public UserResponse getUserById(Long userId) {
        log.warn("AuthService unavailable — cannot fetch email for userId {}", userId);
        return null;
    }
}
