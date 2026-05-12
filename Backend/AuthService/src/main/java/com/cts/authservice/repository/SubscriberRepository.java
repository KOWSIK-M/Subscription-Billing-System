package com.cts.authservice.repository;

import com.cts.authservice.model.Subscriber;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubscriberRepository extends JpaRepository<Subscriber, Long> {

    Optional<Subscriber> findByUserId(Long userId);

    boolean existsByUserId(Long userId);
}
