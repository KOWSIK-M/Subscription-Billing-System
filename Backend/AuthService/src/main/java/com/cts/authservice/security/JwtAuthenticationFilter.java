package com.cts.authservice.security;

import com.cts.authservice.service.CookieService;
import com.cts.authservice.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CookieService cookieService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // Step 1: Try to get the JWT from the cookie
        String token = cookieService.extractAccessToken(request);

        // Step 2: No cookie? Skip — this might be a public endpoint like /auth/login
        if (token == null) {
            log.debug("No access token cookie found for: {} {}", request.getMethod(), request.getRequestURI());
            filterChain.doFilter(request, response);
            return;
        }

        // Step 3: Validate the token
        if (jwtService.isTokenValid(token)) {

            // Step 4: Extract user info from the token
            String username = jwtService.extractUsername(token);
            List<String> roles = jwtService.extractRoles(token);

            // Step 5: Convert roles to Spring Security authorities
            // "ADMIN" → SimpleGrantedAuthority("ROLE_ADMIN")
            // When you write @PreAuthorize("hasRole('ADMIN')"),
            // Spring actually checks for "ROLE_ADMIN" internally.
            List<SimpleGrantedAuthority> authorities = roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            // Step 6: Create the Authentication object
            // Parameters: (principal, credentials, authorities)
            //   principal   = username (who)
            //   credentials = null (we don't need password here, JWT is proof enough)
            //   authorities = roles (what they can do)
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(username, null, authorities);

            // Attach request details (IP address, session ID, etc.) — useful for audit logs
            authentication.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
            );

            // PUT IT IN THE SECURITY CONTEXT
            // From this point on, Spring Security treats this request as authenticated.
            // SecurityContextHolder is a thread-local store — each request has its own.
            SecurityContextHolder.getContext().setAuthentication(authentication);

            log.debug("Authenticated user: {} with roles: {} for: {} {}",
                    username, roles, request.getMethod(), request.getRequestURI());
        } else {
            log.warn("Invalid access token for: {} {}", request.getMethod(), request.getRequestURI());
        }

        // Step 7: Continue to the next filter / controller
        // If token was invalid, SecurityContext remains empty → Spring rejects protected endpoints
        filterChain.doFilter(request, response);
    }
}
