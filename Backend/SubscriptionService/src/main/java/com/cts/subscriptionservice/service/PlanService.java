package com.cts.subscriptionservice.service;

import com.cts.subscriptionservice.dto.request.PlanRequest;
import com.cts.subscriptionservice.model.Plan;

import java.util.List;

public interface PlanService {
    Plan createPlan(PlanRequest req);
    Plan updatePlan(Long id, PlanRequest req);
    void deletePlan(Long id);
    List<Plan> getAllPlans();
    Plan getPlan(Long id);
}
