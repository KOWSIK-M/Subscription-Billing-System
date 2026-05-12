package com.cts.subscriptionservice.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.cts.subscriptionservice.model.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import com.cts.subscriptionservice.model.Subscription;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
	List<Subscription> findByUserId(Long userId);
    List<Subscription> findByUserIdAndNextBillingDate(Long userId,LocalDate nextBillingDate);
    Optional<Subscription> findByIdAndUserId(Long id, Long userId);
    Optional<Subscription> findByUserIdAndStatus(Long userId, SubscriptionStatus status);
    List<Subscription> findByNextBillingDate(LocalDate date);
    boolean existsByUserIdAndPlanIdAndStatus(Long userId, Long planId, SubscriptionStatus status);
}
