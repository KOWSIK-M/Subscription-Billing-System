package com.cts.supportservice.service;

import com.cts.supportservice.client.AuthServiceClient;
import com.cts.supportservice.client.NotificationServiceClient;
import com.cts.supportservice.dto.UserResponse;
import com.cts.supportservice.dto.request.AddReplyRequest;
import com.cts.supportservice.dto.request.CreateTicketRequest;
import com.cts.supportservice.dto.request.NotificationRequest;
import com.cts.supportservice.dto.request.UpdateTicketRequest;
import com.cts.supportservice.dto.response.TicketReplyResponse;
import com.cts.supportservice.dto.response.TicketResponse;
import com.cts.supportservice.exception.TicketNotFoundException;
import com.cts.supportservice.model.SupportTicket;
import com.cts.supportservice.model.TicketReply;
import com.cts.supportservice.model.TicketStatus;
import com.cts.supportservice.repository.SupportTicketRepository;
import com.cts.supportservice.repository.TicketReplyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/** Terminal statuses — tickets in these states are "done" for load-balancing purposes. */
@Service
@RequiredArgsConstructor
@Slf4j
public class SupportTicketService {

    private static final List<TicketStatus> TERMINAL_STATUSES =
            List.of(TicketStatus.RESOLVED, TicketStatus.CLOSED);

    private final SupportTicketRepository ticketRepository;
    private final TicketReplyRepository    replyRepository;
    private final AuthServiceClient        authServiceClient;
    private final NotificationServiceClient notificationServiceClient;

    // ── Subscriber: create ticket ────────────────────────────────────────────────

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

        // Attempt auto-assignment before the first (and only) DB write
        tryAutoAssign(ticket);

        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Ticket {} created by '{}' — status: {}, assigned to: {}",
                saved.getTicketNumber(), username, saved.getStatus(),
                saved.getAssignedAgentName() != null ? saved.getAssignedAgentName() : "none (open queue)");

        sendNotification(userId, "TICKET_CREATED", Map.of(
                "username",     username,
                "ticketNumber", saved.getTicketNumber(),
                "category",     saved.getCategory().name(),
                "subject",      saved.getSubject()
        ));

        return toResponse(saved);
    }

    // ── Subscriber: read ─────────────────────────────────────────────────────────

    public List<TicketResponse> getMyTickets(Long userId) {
        return ticketRepository.findByUserId(userId).stream()
                .sorted(Comparator.comparing(SupportTicket::getCreatedAt).reversed())
                .map(this::toResponse).collect(Collectors.toList());
    }

    // ── Admin: read all ──────────────────────────────────────────────────────────

    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    // ── Support agent: queue ─────────────────────────────────────────────────────

    /** Open queue — tickets not yet claimed by any agent. */
    public List<TicketResponse> getUnassignedTickets() {
        return ticketRepository.findByStatus(TicketStatus.OPEN).stream()
                .sorted(Comparator.comparing(SupportTicket::getCreatedAt))
                .map(this::toResponse).collect(Collectors.toList());
    }

    /** Returns all non-terminal tickets assigned to the given agent. */
    public List<TicketResponse> getMyAssignedTickets(Long agentId) {
        return ticketRepository.findByAssignedAgentId(agentId).stream()
                .filter(t -> !TERMINAL_STATUSES.contains(t.getStatus()))
                .sorted(Comparator.comparing(SupportTicket::getCreatedAt).reversed())
                .map(this::toResponse).collect(Collectors.toList());
    }

    // ── Support agent: take / update ────────────────────────────────────────────

    /** Agent manually claims an OPEN ticket from the queue. */
    public TicketResponse assignTicket(Long ticketId, Long agentId, String agentName) {
        SupportTicket ticket = findOrThrow(ticketId);
        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new IllegalArgumentException("Only OPEN tickets can be taken from the queue.");
        }
        ticket.setAssignedAgentId(agentId);
        ticket.setAssignedAgentName(agentName);
        ticket.setStatus(TicketStatus.ASSIGNED);
        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Ticket {} manually taken by agent '{}'", ticket.getTicketNumber(), agentName);

        sendNotification(saved.getUserId(), "TICKET_ASSIGNED", Map.of(
                "username",     saved.getUsername(),
                "ticketNumber", saved.getTicketNumber(),
                "subject",      saved.getSubject(),
                "agentName",    agentName
        ));
        return toResponse(saved);
    }

    /** Agent updates ticket status (IN_PROGRESS / RESOLVED / CLOSED). */
    public TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request) {
        SupportTicket ticket = findOrThrow(ticketId);
        ticket.setStatus(request.getStatus());
        if (request.getAgentNotes() != null) {
            ticket.setAgentNotes(request.getAgentNotes());
        }
        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Ticket {} → {}", ticket.getTicketNumber(), request.getStatus());

        boolean resolved = TERMINAL_STATUSES.contains(request.getStatus());
        String template = resolved ? "TICKET_RESOLVED" : "TICKET_UPDATED";

        sendNotification(saved.getUserId(), template, Map.of(
                "username",     saved.getUsername(),
                "ticketNumber", saved.getTicketNumber(),
                "subject",      saved.getSubject(),
                "status",       request.getStatus().name().replace("_", " "),
                "agentNotes",   saved.getAgentNotes() != null ? saved.getAgentNotes() : "No notes provided"
        ));
        return toResponse(saved);
    }

    // ── Replies ──────────────────────────────────────────────────────────────────

    public TicketResponse getTicketById(Long ticketId) {
        return toResponse(findOrThrow(ticketId));
    }

    /** Full ticket with reply thread. Support agents see internal notes; subscribers do not. */
    public TicketResponse getTicketWithReplies(Long ticketId, boolean includeInternal) {
        SupportTicket ticket = findOrThrow(ticketId);
        List<TicketReply> replies = includeInternal
                ? replyRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                : replyRepository.findByTicketIdAndInternalFalseOrderByCreatedAtAsc(ticketId);
        TicketResponse response = toResponse(ticket);
        response.setReplies(replies.stream().map(this::toReplyResponse).collect(Collectors.toList()));
        return response;
    }

    /**
     * Post a reply (or internal note) to a ticket.
     *
     * Rules enforced here (in addition to controller-level guards):
     * - If a subscriber replies to a RESOLVED/CLOSED ticket it is re-opened to IN_PROGRESS.
     * - Visible support replies trigger a TICKET_REPLY email notification.
     */
    public TicketReplyResponse addReply(Long ticketId, Long authorId, String authorName,
                                        String authorRole, AddReplyRequest request) {
        SupportTicket ticket = findOrThrow(ticketId);

        TicketReply reply = TicketReply.builder()
                .ticketId(ticketId)
                .authorId(authorId)
                .authorName(authorName)
                .authorRole(authorRole)
                .message(request.getMessage())
                .internal(request.isInternal())
                .build();

        TicketReply saved = replyRepository.save(reply);
        log.info("Reply added to {} by {} (internal={})", ticket.getTicketNumber(), authorName, request.isInternal());

        // Notify subscriber when support sends a visible reply
        if ("SUPPORT".equals(authorRole) && !request.isInternal()) {
            sendNotification(ticket.getUserId(), "TICKET_REPLY", Map.of(
                    "username",     ticket.getUsername(),
                    "ticketNumber", ticket.getTicketNumber(),
                    "subject",      ticket.getSubject(),
                    "agentName",    authorName,
                    "message",      request.getMessage()
            ));
        }

        // Subscriber reply re-opens a resolved / closed ticket
        if ("SUBSCRIBER".equals(authorRole) && TERMINAL_STATUSES.contains(ticket.getStatus())) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
            ticketRepository.save(ticket);
            log.info("Ticket {} re-opened to IN_PROGRESS after subscriber reply", ticket.getTicketNumber());
        }

        return toReplyResponse(saved);
    }

    /** Get replies for a ticket, filtered by visibility. */
    public List<TicketReplyResponse> getReplies(Long ticketId, boolean includeInternal) {
        findOrThrow(ticketId);
        List<TicketReply> replies = includeInternal
                ? replyRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                : replyRepository.findByTicketIdAndInternalFalseOrderByCreatedAtAsc(ticketId);
        return replies.stream().map(this::toReplyResponse).collect(Collectors.toList());
    }

    // ── Auto-assignment ──────────────────────────────────────────────────────────

    /**
     * Attempts to assign the ticket to the available support agent with the
     * fewest active (non-terminal) tickets.
     *
     * If no agents exist or AuthService is unreachable, the ticket stays OPEN
     * and will appear in the manual queue — this never blocks ticket creation.
     */
    private void tryAutoAssign(SupportTicket ticket) {
        try {
            List<UserResponse> agents = authServiceClient.getSupportAgents();
            if (agents == null || agents.isEmpty()) {
                log.info("No support agents registered; ticket {} → open queue", ticket.getTicketNumber());
                return;
            }

            UserResponse best = agents.stream()
                    .filter(a -> a.getId() != null)
                    .min(Comparator.comparingLong(
                            a -> ticketRepository.countByAssignedAgentIdAndStatusNotIn(
                                    a.getId(), TERMINAL_STATUSES)))
                    .orElse(null);

            if (best == null) return;

            String fullName = buildName(best);
            ticket.setAssignedAgentId(best.getId());
            ticket.setAssignedAgentName(fullName);
            ticket.setStatus(TicketStatus.ASSIGNED);
            log.info("Auto-assigning ticket {} to agent '{}' (id={})",
                    ticket.getTicketNumber(), fullName, best.getId());

        } catch (Exception e) {
            log.warn("Auto-assignment skipped for ticket {}: {}. Ticket remains OPEN.",
                    ticket.getTicketNumber(), e.getMessage());
            // Leave status as OPEN so it appears in the manual queue
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────

    /**
     * Generates a unique ticket number.
     * Uses MAX(id)+1 rather than count() so deletes never produce duplicates.
     * If a collision somehow still occurs (extremely unlikely) it increments until free.
     */
    private String generateTicketNumber() {
        Long maxId = ticketRepository.findMaxId();
        long next = (maxId == null ? 0L : maxId) + 1;
        String candidate = String.format("TKT-%04d", next);

        // Safety loop — handles edge cases like manual inserts with out-of-order IDs
        while (ticketRepository.existsByTicketNumber(candidate)) {
            next++;
            candidate = String.format("TKT-%04d", next);
            log.warn("Ticket number collision detected; trying {}", candidate);
        }
        return candidate;
    }

    private void sendNotification(Long userId, String templateName, Map<String, String> placeholders) {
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
                log.info("Notification {} queued for {}", templateName, user.getEmail());
            } catch (Exception e) {
                log.warn("Notification {} failed for userId {}: {}", templateName, userId, e.getMessage());
            }
        });
    }

    private SupportTicket findOrThrow(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found: " + id));
    }

    private String buildName(UserResponse u) {
        String name = ((u.getFirstName() != null ? u.getFirstName() : "") + " "
                     + (u.getLastName()  != null ? u.getLastName()  : "")).trim();
        return name.isBlank() ? u.getUsername() : name;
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
                .replies(Collections.emptyList())
                .build();
    }

    private TicketReplyResponse toReplyResponse(TicketReply r) {
        return TicketReplyResponse.builder()
                .id(r.getId())
                .ticketId(r.getTicketId())
                .authorId(r.getAuthorId())
                .authorName(r.getAuthorName())
                .authorRole(r.getAuthorRole())
                .message(r.getMessage())
                .internal(r.isInternal())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
