package com.cts.supportservice.controller;

/**
 * Support agent account management has been moved to AuthService.
 * Endpoints: POST /users/support-agents, GET /users/support-agents
 * Deactivate/reactivate: POST /users/{id}/deactivate, POST /users/{id}/reactivate
 *
 * Support agents log in via the standard POST /auth/login endpoint.
 * Their JWT carries roles=["SUPPORT"] and is validated by the API Gateway.
 */
public class SupportAgentController {
    // Intentionally empty — all agent management is in AuthService's UserController.
}
