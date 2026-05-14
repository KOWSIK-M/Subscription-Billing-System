package com.cts.subscriptionservice.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.cts.subscriptionservice.model.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import com.cts.subscriptionservice.model.Subscription;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
	List<Subscription> findByUserId(Long userId);
    Optional<Subscription> findByIdAndUserId(Long id, Long userId);
    Optional<Subscription> findByUserIdAndStatus(Long userId, SubscriptionStatus status);
    List<Subscription> findAllByUserIdAndStatus(Long userId, SubscriptionStatus status);
    List<Subscription> findByNextBillingDateLessThanEqualAndStatus(LocalDate date, SubscriptionStatus status);
    List<Subscription> findByNextBillingDateLessThanEqualAndStatusIn(LocalDate date, List<SubscriptionStatus> statuses);
    boolean existsByUserIdAndPlanIdAndStatus(Long userId, Long planId, SubscriptionStatus status);
}
