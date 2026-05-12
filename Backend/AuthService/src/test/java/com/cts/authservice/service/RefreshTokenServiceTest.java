package com.cts.authservice.service;

import com.cts.authservice.config.JwtProperties;
import com.cts.authservice.model.RefreshToken;
import com.cts.authservice.model.Users;
import com.cts.authservice.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private Users testUser;

    @BeforeEach
    void setUp() {
        testUser = Users.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("hashed")
                .build();
    }

    @Test
    @DisplayName("Should create a refresh token with correct expiry")
    void createRefreshToken() {
        when(jwtProperties.getRefreshTokenExpiry()).thenReturn(604800000L); // 7 days
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken token = refreshTokenService.createRefreshToken(testUser);

        assertNotNull(token);
        assertNotNull(token.getToken());         // UUID was generated
        assertEquals(testUser, token.getUser());
        assertFalse(token.isRevoked());
        assertFalse(token.isExpired());

        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should validate a valid refresh token")
    void validateValidToken() {
        RefreshToken token = RefreshToken.builder()
                .token("valid-uuid")
                .user(testUser)
                .expiryDate(Instant.now().plusSeconds(3600)) // expires in 1 hour
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("valid-uuid"))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result = refreshTokenService.validateRefreshToken("valid-uuid");

        assertTrue(result.isPresent());
        assertEquals("valid-uuid", result.get().getToken());
    }

    @Test
    @DisplayName("Should reject a revoked refresh token")
    void validateRevokedToken() {
        RefreshToken token = RefreshToken.builder()
                .token("revoked-uuid")
                .user(testUser)
                .expiryDate(Instant.now().plusSeconds(3600))
                .revoked(true)  // already revoked
                .build();

        when(refreshTokenRepository.findByToken("revoked-uuid"))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result = refreshTokenService.validateRefreshToken("revoked-uuid");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should reject an expired refresh token")
    void validateExpiredToken() {
        RefreshToken token = RefreshToken.builder()
                .token("expired-uuid")
                .user(testUser)
                .expiryDate(Instant.now().minusSeconds(3600)) // expired 1 hour ago
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("expired-uuid"))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result = refreshTokenService.validateRefreshToken("expired-uuid");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should reject a nonexistent token")
    void validateNonexistentToken() {
        when(refreshTokenRepository.findByToken("ghost"))
                .thenReturn(Optional.empty());

        Optional<RefreshToken> result = refreshTokenService.validateRefreshToken("ghost");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should rotate token — revoke old, create new")
    void rotateToken() {
        when(jwtProperties.getRefreshTokenExpiry()).thenReturn(604800000L);

        RefreshToken oldToken = RefreshToken.builder()
                .token("old-uuid")
                .user(testUser)
                .expiryDate(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken newToken = refreshTokenService.rotateRefreshToken(oldToken);

        // Old token should be revoked
        assertTrue(oldToken.isRevoked());

        // New token should be different
        assertNotEquals("old-uuid", newToken.getToken());
        assertFalse(newToken.isRevoked());

        // save() called twice: once for revoking old, once for creating new
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should revoke all tokens for a user")
    void revokeAll() {
        refreshTokenService.revokeAllTokensForUser(1L);

        verify(refreshTokenRepository).revokeAllByUserId(1L);
    }
}