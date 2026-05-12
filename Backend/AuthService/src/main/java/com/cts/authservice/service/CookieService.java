package com.cts.authservice.service;

import com.cts.authservice.config.CookieProperties;
import com.cts.authservice.config.JwtProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CookieService {

    private static final String ACCESS_COOKIE_NAME = "access_token";
    private static final String REFRESH_COOKIE_NAME = "refresh_token";

    private final CookieProperties cookieProperties;
    private final JwtProperties jwtProperties;

    // create cookies (for login & refresh responses)

    // creates an HttpOnly cookie containing the access token

    public ResponseCookie createAccessTokenCookie(String token){
        return ResponseCookie.from(ACCESS_COOKIE_NAME,token)
                .httpOnly(true)                             // JS can't read this
                .secure(cookieProperties.isSecure())        // HTTPS only in prod
                .sameSite(cookieProperties.getSameSite())   // prevent CSRF
                .path("/")                                  // sent for all routes
                .maxAge(jwtProperties.getAccessTokenExpiry() / 1000)  // convert ms → seconds
                .build();
    }

    // creates an HttpOnly cookie containing the refresh token

    public ResponseCookie createRefreshTokenCookie(String token) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .sameSite(cookieProperties.getSameSite())
                .path("/auth")                              // only sent to /auth/* endpoints
                .maxAge(jwtProperties.getRefreshTokenExpiry() / 1000)
                .build();
    }

    public ResponseCookie deleteAccessTokenCookie() {
        return ResponseCookie.from(ACCESS_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .sameSite(cookieProperties.getSameSite())
                .path("/")
                .maxAge(0)      // 0 = delete immediately
                .build();
    }

    public ResponseCookie deleteRefreshTokenCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .sameSite(cookieProperties.getSameSite())
                .path("/auth")
                .maxAge(0)
                .build();
    }

    public String extractAccessToken(HttpServletRequest request) {
        return extractCookie(request, ACCESS_COOKIE_NAME);
    }

    public String extractRefreshToken(HttpServletRequest request) {
        return extractCookie(request, REFRESH_COOKIE_NAME);
    }

    private String extractCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;

        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
