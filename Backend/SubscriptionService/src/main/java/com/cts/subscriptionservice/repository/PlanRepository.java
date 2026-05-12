package com.cts.subscriptionservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cts.subscriptionservice.model.Plan;

public interface PlanRepository extends JpaRepository<Plan, Long> {

}
