package com.cts.subscriptionservice.service.Impl;

import java.util.List;

import com.cts.subscriptionservice.service.PlanService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.cts.subscriptionservice.dto.request.PlanRequest;
import com.cts.subscriptionservice.exception.ResourceNotFoundException;
import com.cts.subscriptionservice.model.BillingCycle;
import com.cts.subscriptionservice.model.Category;
import com.cts.subscriptionservice.model.Plan;
import com.cts.subscriptionservice.model.Tier;
import com.cts.subscriptionservice.repository.PlanRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlanServiceImpl implements PlanService {

    private final PlanRepository planRepo;

    @Override
    public Plan createPlan(PlanRequest req) {

        log.info("Starting plan creation with request: name={}, price={}, billingCycle={}, category={}, tier={}",
                req.getName(), req.getPrice(), req.getBillingCycle(), req.getCategory(), req.getTier());

        Category category = Category.valueOf(req.getCategory().toUpperCase());
        Tier tier = Tier.valueOf(req.getTier().toUpperCase());

        Plan plan = Plan.builder()
                .name(req.getName())
                .price(req.getPrice())
                .billingCycle(BillingCycle.valueOf(req.getBillingCycle().toUpperCase()))
                .category(category)
                .tier(tier)
                .active(true)
                .data(isBlank(req.getData()) ? resolveData(category, tier) : req.getData())
                .speed(isBlank(req.getSpeed()) ? resolveSpeed(category, tier) : req.getSpeed())
                .maxDevices(req.getMaxDevices())
                .ottSupport(req.isOttSupport())
                .build();

        log.debug("Plan entity built: {}", plan);

        Plan saved = planRepo.save(plan);
        log.info("Plan successfully saved with id={}", saved.getId());

        return saved;
    }

    @Override
    public Plan updatePlan(Long id, PlanRequest req) {
        Plan plan = planRepo.findById(id)
                .orElseThrow(() -> {
                    log.error("Plan not found with id={}", id);
                    return new ResourceNotFoundException("Plan not found");
                });

        Category category = Category.valueOf(req.getCategory().toUpperCase());
        Tier tier = Tier.valueOf(req.getTier().toUpperCase());

        plan.setName(req.getName());
        plan.setPrice(req.getPrice());
        plan.setBillingCycle(BillingCycle.valueOf(req.getBillingCycle().toUpperCase()));
        plan.setCategory(category);
        plan.setTier(tier);
        plan.setData(isBlank(req.getData()) ? resolveData(category, tier) : req.getData());
        plan.setSpeed(isBlank(req.getSpeed()) ? resolveSpeed(category, tier) : req.getSpeed());
        plan.setMaxDevices(req.getMaxDevices());
        plan.setOttSupport(req.isOttSupport());

        Plan saved = planRepo.save(plan);
        log.info("Plan updated with id={}", saved.getId());
        return saved;
    }

    @Override
    public void deletePlan(Long id) {
        Plan plan = planRepo.findById(id)
                .orElseThrow(() -> {
                    log.error("Plan not found with id={}", id);
                    return new ResourceNotFoundException("Plan not found");
                });
        planRepo.delete(plan);
        log.info("Plan deleted with id={}", id);
    }

    @Override
    public List<Plan> getAllPlans() {
        log.info("Fetching all plans");
        return planRepo.findAll();
    }

    @Override
    public Plan getPlan(Long id) {
        return planRepo.findById(id)
                .orElseThrow(() -> {
                    log.error("Plan not found with id={}", id);
                    return new ResourceNotFoundException("Plan not found");
                });
    }

    private String resolveData(Category category, Tier tier) {
        if (category == Category.HOME) {
            return switch (tier) {
                case LITE   -> "100 GB";
                case MEDIUM -> "300 GB";
                case HEAVY  -> "Unlimited";
            };
        } else { // OFFICE
            return switch (tier) {
                case LITE   -> "200 GB";
                case MEDIUM -> "500 GB";
                case HEAVY  -> "Unlimited";
            };
        }
    }

    private String resolveSpeed(Category category, Tier tier) {
        if (category == Category.HOME) {
            return switch (tier) {
                case LITE   -> "50 Mbps";
                case MEDIUM -> "150 Mbps";
                case HEAVY  -> "300 Mbps";
            };
        } else { // OFFICE
            return switch (tier) {
                case LITE   -> "100 Mbps";
                case MEDIUM -> "300 Mbps";
                case HEAVY  -> "1 Gbps";
            };
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
