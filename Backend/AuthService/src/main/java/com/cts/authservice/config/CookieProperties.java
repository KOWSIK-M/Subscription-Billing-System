package com.cts.authservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties(prefix = "app.cookie")
@Getter @Setter
public class CookieProperties {
    private String domain;
    private boolean secure;     // true in prod (HTTPS only)
    private String sameSite;    // "Strict" or "Lax"
}