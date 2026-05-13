package com.cts.supportservice.service;

import com.cts.supportservice.config.JwtConfig;
import com.cts.supportservice.dto.request.ChangeAgentPasswordRequest;
import com.cts.supportservice.dto.request.CreateAgentRequest;
import com.cts.supportservice.dto.request.SupportLoginRequest;
import com.cts.supportservice.dto.response.AgentResponse;
import com.cts.supportservice.dto.response.SupportAuthResponse;
import com.cts.supportservice.exception.TicketNotFoundException;
import com.cts.supportservice.model.SupportAgent;
import com.cts.supportservice.repository.SupportAgentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupportAgentService {

    private final SupportAgentRepository agentRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtConfig jwtConfig;

    public AgentResponse createAgent(CreateAgentRequest request, Long adminId, String adminName) {
        if (agentRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists: " + request.getUsername());
        }
        if (agentRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already in use: " + request.getEmail());
        }

        SupportAgent agent = SupportAgent.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .createdByAdminId(adminId)
                .createdByAdminName(adminName)
                .build();

        SupportAgent saved = agentRepository.save(agent);
        log.info("Support agent '{}' created by admin '{}'", saved.getUsername(), adminName);
        return toResponse(saved);
    }

    public SupportAuthResponse login(SupportLoginRequest request) {
        SupportAgent agent = agentRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        if (!agent.isActive()) {
            throw new IllegalArgumentException("This account has been deactivated. Contact your admin.");
        }

        if (!passwordEncoder.matches(request.getPassword(), agent.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        String token = jwtConfig.generateToken(agent.getId(), agent.getUsername());
        log.info("Support agent '{}' logged in", agent.getUsername());

        return SupportAuthResponse.builder()
                .agentId(agent.getId())
                .username(agent.getUsername())
                .email(agent.getEmail())
                .firstName(agent.getFirstName())
                .lastName(agent.getLastName())
                .token(token)
                .message("Login successful")
                .build();
    }

    public AgentResponse getAgentById(Long agentId) {
        return toResponse(findOrThrow(agentId));
    }

    public List<AgentResponse> getAllAgents() {
        return agentRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public AgentResponse deactivateAgent(Long agentId) {
        SupportAgent agent = findOrThrow(agentId);
        agent.setActive(false);
        return toResponse(agentRepository.save(agent));
    }

    public AgentResponse reactivateAgent(Long agentId) {
        SupportAgent agent = findOrThrow(agentId);
        agent.setActive(true);
        return toResponse(agentRepository.save(agent));
    }

    public void changePassword(Long agentId, ChangeAgentPasswordRequest request) {
        SupportAgent agent = findOrThrow(agentId);
        if (!passwordEncoder.matches(request.getCurrentPassword(), agent.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        agent.setPassword(passwordEncoder.encode(request.getNewPassword()));
        agentRepository.save(agent);
        log.info("Password changed for agent '{}'", agent.getUsername());
    }

    private SupportAgent findOrThrow(Long id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException("Support agent not found with id: " + id));
    }

    private AgentResponse toResponse(SupportAgent a) {
        return AgentResponse.builder()
                .id(a.getId())
                .username(a.getUsername())
                .email(a.getEmail())
                .firstName(a.getFirstName())
                .lastName(a.getLastName())
                .active(a.isActive())
                .createdByAdminId(a.getCreatedByAdminId())
                .createdByAdminName(a.getCreatedByAdminName())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
