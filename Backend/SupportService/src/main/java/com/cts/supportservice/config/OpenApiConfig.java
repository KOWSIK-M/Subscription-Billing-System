package com.cts.supportservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger configuration for the Support Service.
 *
 * Authentication note:
 *   All requests reach this service through the API Gateway (port 2000).
 *   The gateway reads the {@code access_token} HttpOnly cookie, validates the JWT,
 *   and injects {@code X-User-Id}, {@code X-Username}, and {@code X-User-Roles}
 *   headers automatically — those headers are therefore HIDDEN from the Swagger UI
 *   (they are not required inputs from the caller).
 *
 *   To test secured endpoints via Swagger UI, log in through the Angular app first
 *   (this sets the {@code access_token} cookie), then come back to Swagger — the
 *   gateway will pick up the cookie automatically for every "Try it out" request.
 */
@Configuration
public class OpenApiConfig {

    private static final String COOKIE_SCHEME = "cookieAuth";

    @Bean
    public OpenAPI supportServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Support Service API")
                        .version("1.0.0")
                        .description("""
                                **Wi-Fi Subscription Billing System — Support Ticket Service**

                                All endpoints are reached via the API Gateway at `http://localhost:2000`.

                                **Authentication:** Log in through the Angular app to receive the \
                                `access_token` HttpOnly cookie. The gateway validates it and forwards \
                                `X-User-Id`, `X-Username`, and `X-User-Roles` headers automatically — \
                                you do **not** need to enter those headers manually.
                                """)
                        .contact(new Contact()
                                .name("SBS Support Team")
                                .email("support@sbs.internal")))
                .addSecurityItem(new SecurityRequirement().addList(COOKIE_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(COOKIE_SCHEME,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)
                                        .name("access_token")
                                        .description("JWT stored as an HttpOnly cookie. " +
                                                "Log in via the Angular app — the cookie is set automatically.")));
    }
}
