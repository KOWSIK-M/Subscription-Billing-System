package com.cts.supportservice.service;

import com.cts.supportservice.client.AuthServiceClient;
import com.cts.supportservice.client.NotificationServiceClient;
import com.cts.supportservice.dto.UserResponse;
import com.cts.supportservice.dto.request.CreateTicketRequest;
import com.cts.supportservice.dto.request.NotificationRequest;
import com.cts.supportservice.dto.request.UpdateTicketRequest;
import com.cts.supportservice.dto.response.TicketResponse;
import com.cts.supportservice.exception.TicketNotFoundException;
import com.cts.supportservice.model.SupportTicket;
import com.cts.supportservice.model.TicketStatus;
import com.cts.supportservice.repository.SupportTicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupportTicketService {

    private final SupportTicketRepository ticketRepository;
    private final AuthServiceClient authServiceClient;
    private final NotificationServiceClient notificationServiceClient;

    public TicketResponse createTicket(Long userId, String username, CreateTicketRequest request) {
        SupportTicket ticket = SupportTicket.builder()
                .ticketNumber(generateTicketNumber())
                .userId(userId)
                .username(username)
                .category(request.getCategory())
                .subject(request.getSubject())
                .description(request.getDescription())
                .status(TicketStatus.OPEN)
                .build();

        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Ticket {} created by user {}", saved.getTicketNumber(), username);

        sendNotification(userId, "TICKET_CREATED", Map.of(
                "username", username,
                "ticketNumber", saved.getTicketNumber(),
                "category", saved.getCategory().name(),
                "subject", saved.getSubject()
        ));

        return toResponse(saved);
    }

    public List<TicketResponse> getMyTickets(Long userId) {
        return ticketRepository.findByUserId(userId).stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public List<TicketResponse> getUnassignedTickets() {
        return ticketRepository.findByStatus(TicketStatus.OPEN).stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public List<TicketResponse> getMyAssignedTickets(Long agentId) {
        return ticketRepository.findByAssignedAgentId(agentId).stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public TicketResponse assignTicket(Long ticketId, Long agentId, String agentName) {
        SupportTicket ticket = findOrThrow(ticketId);
        ticket.setAssignedAgentId(agentId);
        ticket.setAssignedAgentName(agentName);
        ticket.setStatus(TicketStatus.ASSIGNED);
        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Ticket {} assigned to agent '{}'", ticket.getTicketNumber(), agentName);

        sendNotification(saved.getUserId(), "TICKET_ASSIGNED", Map.of(
                "username", saved.getUsername(),
                "ticketNumber", saved.getTicketNumber(),
                "subject", saved.getSubject(),
                "agentName", agentName
        ));

        return toResponse(saved);
    }

    public TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request) {
        SupportTicket ticket = findOrThrow(ticketId);
        ticket.setStatus(request.getStatus());
        if (request.getAgentNotes() != null) {
            ticket.setAgentNotes(request.getAgentNotes());
        }
        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Ticket {} updated to {}", ticket.getTicketNumber(), request.getStatus());

        boolean resolved = request.getStatus() == TicketStatus.RESOLVED
                        || request.getStatus() == TicketStatus.CLOSED;
        String templateName = resolved ? "TICKET_RESOLVED" : "TICKET_UPDATED";

        sendNotification(saved.getUserId(), templateName, Map.of(
                "username", saved.getUsername(),
                "ticketNumber", saved.getTicketNumber(),
                "subject", saved.getSubject(),
                "status", request.getStatus().name().replace("_", " "),
                "agentNotes", saved.getAgentNotes() != null ? saved.getAgentNotes() : "No notes provided"
        ));

        return toResponse(saved);
    }

    public TicketResponse getTicketById(Long ticketId) {
        return toResponse(findOrThrow(ticketId));
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void sendNotification(Long userId, String templateName, Map<String, String> placeholders) {
        // Fire and forget — ticket operations must never be delayed by email sending
        CompletableFuture.runAsync(() -> {
            try {
                UserResponse user = authServiceClient.getUserById(userId);
                if (user == null || user.getEmail() == null) {
                    log.warn("Cannot send {} — no email for userId {}", templateName, userId);
                    return;
                }
                notificationServiceClient.sendNotification(NotificationRequest.builder()
                        .recipientEmail(user.getEmail())
                        .templateName(templateName)
                        .placeholders(placeholders)
                        .build());
                log.info("Notification {} sent to {}", templateName, user.getEmail());
            } catch (Exception e) {
                log.warn("Notification {} failed for userId {}: {}", templateName, userId, e.getMessage());
            }
        });
    }

    private SupportTicket findOrThrow(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found: " + id));
    }

    private String generateTicketNumber() {
        long count = ticketRepository.count() + 1;
        return String.format("TKT-%04d", count);
    }

    private TicketResponse toResponse(SupportTicket t) {
        return TicketResponse.builder()
                .id(t.getId())
                .ticketNumber(t.getTicketNumber())
                .userId(t.getUserId())
                .username(t.getUsername())
                .category(t.getCategory())
                .subject(t.getSubject())
                .description(t.getDescription())
                .status(t.getStatus())
                .assignedAgentId(t.getAssignedAgentId())
                .assignedAgentName(t.getAssignedAgentName())
                .agentNotes(t.getAgentNotes())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
