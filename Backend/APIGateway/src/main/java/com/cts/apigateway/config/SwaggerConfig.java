package com.cts.apigateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI gatewayOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Subscription Billing System — API Gateway")
                        .version("1.0.0")
                        .description(
                                "Aggregated API documentation for all microservices. " +
                                "Use the top-right selector to switch between services. " +
                                "Authenticate first via POST /auth/login, then set the " +
                                "returned access_token cookie before calling secured endpoints."
                        ));
    }
}

