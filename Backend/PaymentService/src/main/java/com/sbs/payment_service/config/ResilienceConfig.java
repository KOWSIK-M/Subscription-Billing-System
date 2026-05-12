// this class has resislience realted configuration and acts as a placeholder for future resilience setup (circuit break)
// rely on application.properties
package com.sbs.payment_service.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class ResilienceConfig {
    // circuit breaker config is handled in the application.properties
    // this class is ready for any extra custom config if needed

    // circuit breaker is a safety mechanism in software, it stops making call to a service
    // that is failing, so our system doesn't keep breaking itself.

    // cascading failure means - when we call any service again and again but it doesn't respond
    // so eventually it crashes our service.


    // how it works:
    // it monitors last 5 stripe api call
    // if 50% or more fails -> circuit opens (calls are blocked immediately)
    // when circuit is open -> calls fo to fallback method
    // after 10 sec -> circuit again goes to half-open (allows few test call)
    // tries 3 calls -> if success -> circuit close again (service is healthy)

    // retries failed stripe calls 3 times
    // wait 2 sec between each retry
}
