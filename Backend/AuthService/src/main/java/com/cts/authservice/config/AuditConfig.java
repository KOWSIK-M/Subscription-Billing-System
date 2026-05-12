package com.cts.authservice.config;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Enables JPA Auditing so @CreatedBy and @LastModifiedBy
 * are filled automatically.
 *
 * How it works:
 *   1. User logs in → JWT is validated → SecurityContext holds their username
 *   2. User creates/updates an entity → Spring calls auditorProvider()
 *   3. We read the username from SecurityContext and return it
 *   4. Spring sets it as created_by or updated_by
 *
 * For unauthenticated actions (e.g. user registration, system jobs),
 * there's no user in SecurityContext → we return "SYSTEM".
 */

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class AuditConfig {

	@Bean
	public AuditorAware<String> auditorProvider(){
		return () -> {
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();
			
			if(auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
				return Optional.of("SYSTEM");
			}
			return Optional.of(auth.getName());
		};
	}
}
