package com.cts.authservice.service;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.cts.authservice.config.JwtProperties;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

	private final JwtProperties jwtProperties;
	private SecretKey signingKey;
	
	@PostConstruct // runs once after the bean is created
	public void init() {
		byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        log.info("Jwt signing key initialized successfully");
	}

    // create jwt token

    public String generateAccessToken(String username,Long userId, List<String> roles) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.getAccessTokenExpiry());

        String token = Jwts.builder()
                .subject(username)                   // who this token is for
                .claim("userId",userId)        // user's id to send for sub & payment services
                .claim("roles", roles)         // what they're allowed to do
                .issuedAt(now)                       // when it was created
                .expiration(expiry)                  // when it dies
                .signWith(signingKey)                // sign with our secret
                .compact();

        log.info("Access token generated for user: {} (id: {})", username, userId);
        log.debug("Token roles: {}, expires at: {}",roles,expiry);

        return token;
    }

    // validate

    public boolean isTokenValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("JWT token expired: {}", e.getMessage());
            return false;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    // extract claims

    // extract user id from token
    public Long extractUserId(String token) {
        return parseToken(token).getPayload().get("userId", Long.class);
    }

    // extract username from token
    public String extractUsername(String token) {
        return parseToken(token).getPayload().getSubject();
    }

    // extract roles from token
    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        return parseToken(token).getPayload().get("roles", List.class);
    }


    private Jws<Claims> parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)     // verify signature with our key
                .build()
                .parseSignedClaims(token);  // parse + validate expiry
    }
}
