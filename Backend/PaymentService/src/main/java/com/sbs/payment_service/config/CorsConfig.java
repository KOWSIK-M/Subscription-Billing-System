package com.sbs.payment_service.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
// without CORS browser block request
@Configuration
public class CorsConfig implements WebMvcConfigurer { // implement this because customize how webmvc behave
    // sets up CORS rules for incoming requests
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // applies to all endpoint
                .allowedOriginPatterns("*") // req from any frontend origin
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Set-Cookie")
                .allowCredentials(false) // cookies/auth headers won't be sent by browser
                .maxAge(3600); // cache this config for 1 hour
    }
}

