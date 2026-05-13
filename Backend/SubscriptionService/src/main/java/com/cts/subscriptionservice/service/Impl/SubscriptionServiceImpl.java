package com.cts.subscriptionservice.service.Impl;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import com.cts.subscriptionservice.dto.request.SubscribeRequest;
import com.cts.subscriptionservice.dto.response.SubscribeResponse;
import com.cts.subscriptionservice.service.SubscriptionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cts.subscriptionservice.exception.InvalidRequestException;
import com.cts.subscriptionservice.exception.ResourceNotFoundException;
import com.cts.subscriptionservice.model.Plan;
import com.cts.subscriptionservice.model.Subscription;
import com.cts.subscriptionservice.model.SubscriptionStatus;
import com.cts.subscriptionservice.repository.PlanRepository;
import com.cts.subscriptionservice.repository.SubscriptionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepo;
    private final PlanRepository planRepo;

    @Override
    public Subscription getSubscription(Long id) {
        log.info("Fetching subscription with id={}", id);
        Subscription sub = subscriptionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
        return autoExpireIfDue(sub);
    }

    @Override
    public List<Subscription> getSubscriptionsByUser(Long userId) {
        log.info("Fetching subscriptions for userId={}", userId);
        List<Subscription> subs = subscriptionRepo.findByUserId(userId);
        subs.forEach(this::autoExpireIfDue);
        return subs;
    }

    /**
     * If a subscription is still ACTIVE but its nextBillingDate has already passed,
     * flip it to EXPIRED and persist. Keeps the DB and UI in sync automatically.
     * No-op for any other status (CANCELLED stays CANCELLED, EXPIRED stays EXPIRED).
     */
    private Subscription autoExpireIfDue(Subscription sub) {
        if (sub.getStatus() == SubscriptionStatus.ACTIVE
                && sub.getNextBillingDate() != null
                && !sub.getNextBillingDate().isAfter(LocalDate.now())) {
            sub.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepo.save(sub);
            log.info("autoExpireIfDue: subscription {} flipped ACTIVE → EXPIRED (nextBillingDate={})",
                    sub.getId(), sub.getNextBillingDate());
        }
        return sub;
    }

    @Override
    public List<Subscription> getSubscriptionsDueToday() {
        LocalDate today = LocalDate.now();
        log.info("Fetching ACTIVE/EXPIRED subscriptions due on or before {}", today);
        // Include EXPIRED so the lazy auto-billing in BillingService can still find a
        // subscription whose status already flipped to EXPIRED but for which no
        // PENDING invoice has been raised yet (BillingService dedupes on existing PENDING).
        return subscriptionRepo.findByNextBillingDateLessThanEqualAndStatusIn(
                today, Arrays.asList(SubscriptionStatus.ACTIVE, SubscriptionStatus.EXPIRED));
    }

    @Override
    public Subscription cancelSubscription(Long id, Long userId) {
        log.info("Cancelling subscription id={} for userId={}", id, userId);
        Subscription subscription = subscriptionRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found for this user"));
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        return subscriptionRepo.save(subscription);
    }

    @Override
    public Subscription cancelSubscriptionAsAdmin(Long id) {
        log.info("Admin cancelling subscription id={}", id);
        Subscription subscription = subscriptionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        return subscriptionRepo.save(subscription);
    }

    @Override
    @Transactional
    public SubscribeResponse subscribe(Long userId, SubscribeRequest req) {
        log.info("subscribe: userId={}, planId={}", userId, req.getPlanId());

        Plan plan = planRepo.findById(req.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found"));

        List<Subscription> activeList = subscriptionRepo.findAllByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE);
        List<Subscription> expiredList = subscriptionRepo.findAllByUserIdAndStatus(userId, SubscriptionStatus.EXPIRED);
        boolean hadActivePlan = !activeList.isEmpty() || !expiredList.isEmpty();
        for (Subscription s : activeList) {
            s.setStatus(SubscriptionStatus.CANCELLED);
            subscriptionRepo.save(s);
            log.info("subscribe: cancelled existing ACTIVE subscription id={} for userId={}", s.getId(), userId);
        }
        for (Subscription s : expiredList) {
            s.setStatus(SubscriptionStatus.CANCELLED);
            subscriptionRepo.save(s);
            log.info("subscribe: cancelled existing EXPIRED subscription id={} for userId={}", s.getId(), userId);
        }

        Subscription sub = buildSubscription(userId, plan, LocalDate.now(), SubscriptionStatus.ACTIVE);
        Subscription saved = subscriptionRepo.save(sub);
        log.info("subscribe: new subscription id={} activated for userId={}, planId={}", saved.getId(), userId, plan.getId());

        if (hadActivePlan) {
            return new SubscribeResponse("Your previous plan has been cancelled and the new plan is now active.", saved);
        }
        return new SubscribeResponse("Subscription activated successfully.", saved);
    }

    @Override
    @Transactional
    public Subscription renewSubscription(Long id) {
        Subscription sub = subscriptionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found: " + id));

        LocalDate currentNext = sub.getNextBillingDate();
        LocalDate newNext;
        switch (sub.getPlan().getBillingCycle()) {
            case MONTHLY -> newNext = currentNext.plusMonths(1);
            case YEARLY  -> newNext = currentNext.plusYears(1);
            default      -> throw new InvalidRequestException("Unsupported billing cycle");
        }

        sub.setStartDate(currentNext);
        sub.setNextBillingDate(newNext);
        // If the subscription was EXPIRED (billing was due), revive it to ACTIVE
        // now that the renewal payment has been received.
        if (sub.getStatus() == SubscriptionStatus.EXPIRED) {
            sub.setStatus(SubscriptionStatus.ACTIVE);
            log.info("renewSubscription: subscription {} reactivated EXPIRED → ACTIVE", id);
        }
        Subscription saved = subscriptionRepo.save(sub);
        log.info("renewSubscription: subscription {} nextBillingDate advanced from {} to {}", id, currentNext, newNext);
        return saved;
    }

    private Subscription buildSubscription(Long userId, Plan plan, LocalDate startDate, SubscriptionStatus status) {
        Subscription sub = new Subscription();
        sub.setUserId(userId);
        sub.setPlan(plan);
        sub.setStartDate(startDate);
        sub.setStatus(status);
        switch (plan.getBillingCycle()) {
            case MONTHLY -> sub.setNextBillingDate(startDate.plusMonths(1));
            case YEARLY  -> sub.setNextBillingDate(startDate.plusYears(1));
            default      -> throw new InvalidRequestException("Unsupported billing cycle");
        }
        return sub;
    }
}
