package com.cts.supportservice.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

@Slf4j
@Component
public class JwtConfig {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiry-ms:86400000}")
    private long expiryMs;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        log.info("SupportService JWT config initialised");
    }

    /**
     * Issues a JWT identical in structure to the one AuthService issues,
     * so the API Gateway validates it with the shared secret.
     * claims: subject=username, userId=agentId, roles=["SUPPORT"]
     */
    public String generateToken(Long agentId, String username) {
        return Jwts.builder()
                .subject(username)
                .claim("userId", agentId)
                .claim("roles", List.of("SUPPORT"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiryMs))
                .signWith(signingKey)
                .compact();
    }
}
