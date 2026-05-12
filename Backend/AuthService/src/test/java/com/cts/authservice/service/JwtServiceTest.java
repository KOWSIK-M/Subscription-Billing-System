package com.cts.authservice.service;

import com.cts.authservice.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("this-is-a-test-secret-key-that-is-at-least-256-bits-long-for-hmac");
        props.setAccessTokenExpiry(900000L);
        props.setRefreshTokenExpiry(604800000L);

        jwtService = new JwtService(props);
        jwtService.init();
    }

    @Test
    @DisplayName("Should generate a valid token and extract username")
    void generateAndExtractUsername() {
        String token = jwtService.generateAccessToken("alice", 1L, List.of("SUBSCRIBER"));

        assertNotNull(token);
        assertEquals("alice", jwtService.extractUsername(token));
    }

    @Test
    @DisplayName("Should extract userId from token")
    void extractUserId() {
        String token = jwtService.generateAccessToken("alice", 42L, List.of("SUBSCRIBER"));

        assertEquals(42L, jwtService.extractUserId(token));
    }

    @Test
    @DisplayName("Should extract roles from token")
    void extractRoles() {
        List<String> roles = List.of("SUBSCRIBER", "ADMIN");
        String token = jwtService.generateAccessToken("bob", 2L, roles);

        List<String> extracted = jwtService.extractRoles(token);
        assertEquals(2, extracted.size());
        assertTrue(extracted.contains("SUBSCRIBER"));
        assertTrue(extracted.contains("ADMIN"));
    }

    @Test
    @DisplayName("Should validate a valid token")
    void validToken() {
        String token = jwtService.generateAccessToken("alice", 1L, List.of("SUBSCRIBER"));
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    @DisplayName("Should reject a tampered token")
    void tamperedToken() {
        String token = jwtService.generateAccessToken("alice", 1L, List.of("SUBSCRIBER"));
        String tampered = token.substring(0, token.length() - 1) + "X";
        assertFalse(jwtService.isTokenValid(tampered));
    }

    @Test
    @DisplayName("Should reject a completely garbage token")
    void garbageToken() {
        assertFalse(jwtService.isTokenValid("not.a.real.token"));
    }

    @Test
    @DisplayName("Should reject null token")
    void nullToken() {
        assertFalse(jwtService.isTokenValid(null));
    }

    @Test
    @DisplayName("Should reject expired token")
    void expiredToken() {
        JwtProperties props = new JwtProperties();
        props.setSecret("this-is-a-test-secret-key-that-is-at-least-256-bits-long-for-hmac");
        props.setAccessTokenExpiry(0L);
        props.setRefreshTokenExpiry(0L);

        JwtService expiredJwtService = new JwtService(props);
        expiredJwtService.init();

        String token = expiredJwtService.generateAccessToken("alice", 1L, List.of("SUBSCRIBER"));

        try { Thread.sleep(10); } catch (InterruptedException ignored) {}

        assertFalse(expiredJwtService.isTokenValid(token));
    }

    @Test
    @DisplayName("Token generated with different secret should be invalid")
    void differentSecret() {
        String token = jwtService.generateAccessToken("alice", 1L, List.of("SUBSCRIBER"));

        JwtProperties otherProps = new JwtProperties();
        otherProps.setSecret("a-completely-different-secret-key-that-is-also-256-bits-long-ok");
        otherProps.setAccessTokenExpiry(900000L);
        otherProps.setRefreshTokenExpiry(604800000L);

        JwtService otherService = new JwtService(otherProps);
        otherService.init();

        assertFalse(otherService.isTokenValid(token));
    }
}