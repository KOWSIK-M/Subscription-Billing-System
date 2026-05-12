package com.cts.subscriptionservice.service.Impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.cts.subscriptionservice.dto.request.SubscribeRequest;
import com.cts.subscriptionservice.dto.response.SubscribeResponse;
import com.cts.subscriptionservice.service.SubscriptionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.cts.subscriptionservice.dto.request.SubscriptionRequest;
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
    public Subscription createSubscription(SubscriptionRequest req) {
        log.info("Creating subscription for userId={} and planId={}", req.getUserId(), req.getPlanId());

        // Check for duplicate active subscription
        boolean alreadySubscribed = subscriptionRepo
                .existsByUserIdAndPlanIdAndStatus(req.getUserId(), req.getPlanId(), SubscriptionStatus.ACTIVE);
        if (alreadySubscribed) {
            throw new InvalidRequestException("User already has an active subscription for this plan");
        }

        Plan plan = planRepo.findById(req.getPlanId())
                .orElseThrow(() -> {
                    log.error("Plan not found with id={}", req.getPlanId());
                    return new ResourceNotFoundException("Plan not found");
                });

        Subscription sub = new Subscription();
        sub.setUserId(req.getUserId());
        sub.setPlan(plan);
        sub.setStartDate(req.getStartDate());
        switch (plan.getBillingCycle()) {
            case MONTHLY -> sub.setNextBillingDate(req.getStartDate().plusMonths(1));
            case YEARLY  -> sub.setNextBillingDate(req.getStartDate().plusYears(1));
            default      -> {
                log.warn("Unsupported billing cycle {}", plan.getBillingCycle());
                throw new InvalidRequestException("Unsupported billing cycle");
            }
        }
        Subscription saved = subscriptionRepo.save(sub);
        log.info("Subscription created with id={}", saved.getId());
        return saved;
    }

    @Override
    public Subscription getSubscription(Long id) {
        log.info("Fetching subscription with id={}", id);
        return subscriptionRepo.findById(id)
                .orElseThrow(() -> {
                    log.error("Subscription not found with id={}", id);
                    return new ResourceNotFoundException("Subscription not found");
                });
    }

    @Override
    public List<Subscription> getSubscriptionsByUser(Long userId) {
        log.info("Fetching subscriptions for userId={}", userId);
        return subscriptionRepo.findByUserId(userId);
    }

    @Override
    public List<Subscription> getSubscriptionsDueToday(Long userId) {
        LocalDate today = LocalDate.now();
        log.info("Fetching subscriptions due on {}", today);
        return subscriptionRepo.findByUserIdAndNextBillingDate(userId, today);
    }

    // for admin to view
    @Override
    public List<Subscription> getSubscriptionsDueToday() {
        LocalDate today = LocalDate.now();
        log.info("Fetching ALL subscriptions due on {}", today);
        return subscriptionRepo.findByNextBillingDate(today);
    }

    @Override
    public Subscription cancelSubscription(Long id, Long userId) {
        log.info("Cancelling subscription with id={}", id);

        Subscription subscription = subscriptionRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found for this user"));

        boolean wasActive = subscription.getStatus() == SubscriptionStatus.ACTIVE;

        subscription.setStatus(SubscriptionStatus.CANCELLED);
        Subscription updated = subscriptionRepo.save(subscription);
        log.info("Subscription with id={} cancelled successfully", updated.getId());

        // If an ACTIVE plan was cancelled, auto-activate any SCHEDULED plan immediately
        if (wasActive) {
            subscriptionRepo.findByUserIdAndStatus(userId, SubscriptionStatus.SCHEDULED)
                .ifPresent(scheduled -> {
                    LocalDate today = LocalDate.now();
                    scheduled.setStartDate(today);
                    switch (scheduled.getPlan().getBillingCycle()) {
                        case MONTHLY -> scheduled.setNextBillingDate(today.plusMonths(1));
                        case YEARLY  -> scheduled.setNextBillingDate(today.plusYears(1));
                        default -> throw new InvalidRequestException("Unsupported billing cycle");
                    }
                    scheduled.setStatus(SubscriptionStatus.ACTIVE);
                    subscriptionRepo.save(scheduled);
                    log.info("Scheduled subscription id={} auto-activated after active plan cancellation", scheduled.getId());
                });
        }

        return updated;
    }

    @Override
    public Subscription cancelSubscriptionAsAdmin(Long id) {
        log.info("Admin cancelling subscription with id={}", id);
        Subscription subscription = subscriptionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        Subscription updated = subscriptionRepo.save(subscription);
        log.info("Subscription with id={} cancelled by admin", updated.getId());
        return updated;
    }

    @Override
    public SubscribeResponse subscribe(Long userId, SubscribeRequest req) {
        log.info("subscribe: userId={}, planId={}, mode={}", userId, req.getPlanId(), req.getActivationMode());

        Plan plan = planRepo.findById(req.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found"));

        Optional<Subscription> activeOpt = subscriptionRepo.findByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE);

        if (activeOpt.isEmpty()) {
            // No active plan — just create a new ACTIVE subscription
            Subscription sub = buildSubscription(userId, plan, LocalDate.now(), SubscriptionStatus.ACTIVE);
            Subscription saved = subscriptionRepo.save(sub);
            return new SubscribeResponse("Subscription activated successfully.", saved);
        }

        Subscription activeSub = activeOpt.get();

        if (activeSub.getPlan() != null && activeSub.getPlan().getId() == plan.getId()) {
            // Same plan as current active plan — schedule for after expiry (replace any existing SCHEDULED)
            cancelExistingScheduled(userId);
            Subscription scheduled = buildSubscription(userId, plan, activeSub.getNextBillingDate(), SubscriptionStatus.SCHEDULED);
            Subscription saved = subscriptionRepo.save(scheduled);
            return new SubscribeResponse("This is already your current plan. A new subscription has been scheduled to start after your current plan expires on " + activeSub.getNextBillingDate() + ".", saved);
        }

        // Different plan
        String mode = req.getActivationMode() == null ? "IMMEDIATE" : req.getActivationMode().toUpperCase();

        if ("IMMEDIATE".equals(mode)) {
            // Cancel current plan (and any scheduled plan) then activate new one now
            cancelExistingScheduled(userId);
            activeSub.setStatus(SubscriptionStatus.CANCELLED);
            subscriptionRepo.save(activeSub);
            Subscription sub = buildSubscription(userId, plan, LocalDate.now(), SubscriptionStatus.ACTIVE);
            Subscription saved = subscriptionRepo.save(sub);
            return new SubscribeResponse("Your previous plan has been cancelled and the new plan is now active.", saved);
        } else {
            // Schedule new plan to start after current ends — only one SCHEDULED allowed, replace existing
            cancelExistingScheduled(userId);
            Subscription scheduled = buildSubscription(userId, plan, activeSub.getNextBillingDate(), SubscriptionStatus.SCHEDULED);
            Subscription saved = subscriptionRepo.save(scheduled);
            return new SubscribeResponse("Your new plan has been scheduled and will activate on " + activeSub.getNextBillingDate() + " when your current plan expires.", saved);
        }
    }

    /** Cancel any existing SCHEDULED subscription for the user (only one upcoming plan allowed). */
    private void cancelExistingScheduled(Long userId) {
        subscriptionRepo.findByUserIdAndStatus(userId, SubscriptionStatus.SCHEDULED)
            .ifPresent(existing -> {
                existing.setStatus(SubscriptionStatus.CANCELLED);
                subscriptionRepo.save(existing);
                log.info("Cancelled existing scheduled subscription id={} (replaced by new one)", existing.getId());
            });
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

    public void handleStatus(Long userId, String status, Long planId) {
        if ("SUCCESS".equalsIgnoreCase(status)) {
            SubscriptionRequest req = new SubscriptionRequest();
            req.setUserId(userId);
            req.setPlanId(planId);
            req.setStartDate(LocalDate.now());

            createSubscription(req);
        } else {
            System.out.println("Payment failed for userId=" + userId);
        }
    }


}
