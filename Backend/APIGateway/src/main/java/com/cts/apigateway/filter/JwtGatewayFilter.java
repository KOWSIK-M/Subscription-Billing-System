package com.cts.apigateway.filter;

import com.cts.apigateway.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;

/*
 * Exactly like your Auth Service's JwtAuthenticationFilter,
 * but instead of setting SecurityContext, it adds X- headers
 * for downstream services.
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private final JwtProperties jwtProperties;
    private SecretKey signingKey;

    // Paths that NEVER need authentication (any HTTP method)
    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth/login",
            "/auth/register",
            "/auth/logout",
            "/auth/refresh",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/auth/verify-otp",
            "/auth/resend-otp",
            "/support/auth/login",   // support staff login — no JWT yet
            "/support/auth/logout",  // support staff logout — cookie may be expired
            "/payments/webhook",     // payment provider callback — no auth
            "/actuator",             // health checks — no auth needed
            "/v3/api-docs",
            "/swagger-ui",
            "/aggregate"             // proxied per-service OpenAPI specs
    );

    // Paths that are public ONLY for GET requests
    // POST /plans requires ADMIN — needs JWT + headers
    private static final List<String> GET_ONLY_PUBLIC_PATHS = List.of(
            "/plans"    // GET /plans/all and GET /plans/{id} are public; POST /plans needs auth
    );

    @PostConstruct
    public void init() {
        byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        log.info("Gateway JWT filter initialized");
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Always allow browser CORS preflight through the gateway.
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();

        // Step 1: Skip public paths
        if (isPublicPath(path, method)) {
            log.debug("Public path, skipping auth: {} {}", method, path);
            return chain.filter(exchange);
        }

        // Step 2: Read access_token from cookie
        // Step 2: Read access_token from cookie
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst("access_token");

        // ADD THIS
        log.info("=== Path: {} | All cookies: {} | access_token: {}",
                path,
                exchange.getRequest().getCookies().keySet(),
                cookie != null ? "FOUND (length=" + cookie.getValue().length() + ")" : "NULL");

        if (cookie == null) {
            log.warn("No access_token cookie for: {}", path);
            return unauthorized(exchange);
        }

        // Step 3: Validate JWT
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(cookie.getValue())
                    .getPayload();

            String username = claims.getSubject();
            Long userId = claims.get("userId", Long.class);
            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);

            log.debug("Gateway authenticated: {} (id:{}) roles:{} for: {}",
                    username, userId, roles, path);

            // Step 4: Add user info as headers for downstream services
            // This way, downstream services don't need to parse the JWT again
            ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                    .header("X-User-Id", String.valueOf(userId))
                    .header("X-Username", username)
                    .header("X-User-Roles", String.join(",", roles))
                    .build();

            return chain.filter(exchange.mutate().request(modifiedRequest).build());

        } catch (Exception e) {
            log.warn("Invalid JWT at gateway for: {} — {}", path, e.getMessage());
            return unauthorized(exchange);
        }
    }

    @Override
    public int getOrder() {
        // Run before all other filters (lowest number = highest priority)
        return -1;
    }

    private boolean isPublicPath(String path, HttpMethod method) {
        // Always public regardless of method
        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            return true;
        }
        // Public only for GET (read-only access)
        if (HttpMethod.GET.equals(method)) {
            return GET_ONLY_PUBLIC_PATHS.stream().anyMatch(path::startsWith);
        }
        return false;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }
}

/**
 * Global filter that runs on EVERY request passing through the gateway.
 *
 * WHAT IT DOES:
 *   1. Check if the request path is public (login, register, etc.)
 *      → if yes, let it through without any check
 *   2. Read the access_token cookie
 *   3. Validate the JWT (signature + expiry)
 *   4. If valid → extract userId, username, roles from the JWT
 *      → add them as HTTP headers so downstream services can read them
 *   5. If invalid → return 401 immediately (request never reaches the service)
 *
 * WHY VALIDATE AT GATEWAY?
 *   - First line of defense — bad tokens are rejected before hitting any service
 *   - Downstream services can trust the headers the gateway adds
 *   - Centralizes security — you don't rely on every service validating correctly
 *
 * IMPORTANT: Spring Cloud Gateway is REACTIVE (uses WebFlux, not MVC).
 *   That's why we use ServerWebExchange, Mono, HttpCookie
 *   instead of HttpServletRequest, Cookie.
 */