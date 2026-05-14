package com.cts.supportservice.controller;

import com.cts.supportservice.dto.request.ChangeAgentPasswordRequest;
import com.cts.supportservice.dto.request.CreateAgentRequest;
import com.cts.supportservice.dto.response.AgentResponse;
import com.cts.supportservice.service.SupportAgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-facing endpoints for managing support agents in the support service database.
 *
 * When an admin creates a support agent via AuthService (POST /users/support-agents),
 * this endpoint must also be called so the agent is registered in the support_agents
 * table and can log in to the support portal.
 */
@Slf4j
@RestController
@RequestMapping("/support/agents")
@RequiredArgsConstructor
public class SupportAgentController {

    private final SupportAgentService agentService;

    /**
     * POST /support/agents
     * Called by admin (via frontend) after creating the user in AuthService,
     * to register the agent in the support_agents table so they can log in.
     */
    @PostMapping
    public ResponseEntity<?> createAgent(
            @RequestHeader(value = "X-User-Roles", defaultValue = "") String roles,
            @RequestHeader(value = "X-User-Id",   defaultValue = "0") Long adminId,
            @RequestHeader(value = "X-Username",  defaultValue = "") String adminName,
            @Valid @RequestBody CreateAgentRequest request) {

        if (!roles.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only admins can create support agents."));
        }

        try {
            AgentResponse agent = agentService.createAgent(request, adminId, adminName);
            log.info("Support agent '{}' registered in support_agents by admin '{}'",
                    agent.getUsername(), adminName);
            return ResponseEntity.ok(agent);
        } catch (IllegalArgumentException e) {
            // username or email already exists in support_agents — treat as success
            // (agent may have been created before; avoid duplicate error blocking the admin)
            log.warn("Support agent sync: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /support/agents
     * List all support agents registered in the support portal.
     */
    @GetMapping
    public ResponseEntity<List<AgentResponse>> getAllAgents(
            @RequestHeader(value = "X-User-Roles", defaultValue = "") String roles) {
        if (!roles.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(agentService.getAllAgents());
    }

    /**
     * POST /support/agents/{id}/deactivate
     */
    @PostMapping("/{id}/deactivate")
    public ResponseEntity<AgentResponse> deactivate(
            @RequestHeader(value = "X-User-Roles", defaultValue = "") String roles,
            @PathVariable Long id) {
        if (!roles.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(agentService.deactivateAgent(id));
    }

    /**
     * POST /support/agents/{id}/reactivate
     */
    @PostMapping("/{id}/reactivate")
    public ResponseEntity<AgentResponse> reactivate(
            @RequestHeader(value = "X-User-Roles", defaultValue = "") String roles,
            @PathVariable Long id) {
        if (!roles.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(agentService.reactivateAgent(id));
    }
}
