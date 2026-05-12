package com.cts.subscriptionservice.controller;

import com.cts.subscriptionservice.dto.request.PlanRequest;
import com.cts.subscriptionservice.exception.AccessDeniedException;
import com.cts.subscriptionservice.model.Plan;
import com.cts.subscriptionservice.service.PlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("plans")
@RequiredArgsConstructor
@Slf4j
public class PlanController {

    private final PlanService planService;

    /**
     *   Read X-User-Roles from Gateway header. The Gateway already
     *   validated the JWT and extracted roles. No Feign call needed
     *   for authorization.
     */

    @PostMapping
    public ResponseEntity<Plan> createPlan(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @RequestBody PlanRequest request
    ) {
        // Check role from Gateway header — no Feign call needed
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            throw new AccessDeniedException("Only ADMIN can create plans");
        }

        log.info("Admin (userId:{}) creating plan: {}", userId, request.getName());
        Plan plan = planService.createPlan(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(plan);
    }


    @PutMapping("/{id}")
    public ResponseEntity<Plan> updatePlan(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id,
            @RequestBody PlanRequest request
    ) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            throw new AccessDeniedException("Only ADMIN can update plans");
        }
        log.info("Admin (userId:{}) updating plan id={}", userId, id);
        return ResponseEntity.ok(planService.updatePlan(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePlan(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id
    ) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            throw new AccessDeniedException("Only ADMIN can delete plans");
        }
        log.info("Admin (userId:{}) deleting plan id={}", userId, id);
        planService.deletePlan(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/all")
    public ResponseEntity<List<Plan>> getAllPlans() {

        log.info("Fetching all plans");
        return ResponseEntity.ok(planService.getAllPlans());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Plan> getPlan(@PathVariable Long id) {
        log.info("Fetching plan with id={}", id);
        return ResponseEntity.ok(planService.getPlan(id));
    }
}
