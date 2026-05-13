package com.cts.supportservice.repository;

import com.cts.supportservice.model.SupportAgent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SupportAgentRepository extends JpaRepository<SupportAgent, Long> {
    Optional<SupportAgent> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
