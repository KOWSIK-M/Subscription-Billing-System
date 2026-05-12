package com.sbs.payment_service.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration // this class contain spring setup instruction, no business logic
@EnableAsync        // allows usage of @Async on methods for background execution
@EnableScheduling   // enables scheduled jobs using @Scheduled
public class AsyncConfig {
}