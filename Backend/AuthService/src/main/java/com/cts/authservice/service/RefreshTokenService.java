package com.cts.authservice.service;

import com.cts.authservice.config.JwtProperties;
import com.cts.authservice.model.RefreshToken;
import com.cts.authservice.model.Users;
import com.cts.authservice.repository.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;

    public RefreshToken createRefreshToken(Users user) {
        RefreshToken token = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())   // random opaque string
                .expiryDate(Instant.now().plusMillis(jwtProperties.getRefreshTokenExpiry()))
                .revoked(false)
                .build();

        RefreshToken rf = refreshTokenRepository.save(token);
        log.info("Refresh token created for user: {}",user.getUsername());

        return rf;
    }

    public Optional<RefreshToken> validateRefreshToken(String token) {
        return refreshTokenRepository.findByToken(token)
                .filter(rt -> !rt.isRevoked())
                .filter(rt -> !rt.isExpired());
    }

    @Transactional
    public RefreshToken rotateRefreshToken(RefreshToken oldToken) {
        oldToken.setRevoked(true);
        refreshTokenRepository.save(oldToken);
        log.info("Old refresh token revoked for user: {}", oldToken.getUser().getUsername());

        RefreshToken newToken = createRefreshToken(oldToken.getUser());
        log.info("Refresh token rotated for user: {}", oldToken.getUser().getUsername());
        return newToken;
    }

    @Transactional
    public void revokeAllTokensForUser(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
        log.info("All refresh tokens revoked for userId: {}", userId);
    }
}
