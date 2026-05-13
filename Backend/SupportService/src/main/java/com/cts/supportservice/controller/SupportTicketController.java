package com.cts.supportservice.controller;

import com.cts.supportservice.dto.request.CreateTicketRequest;
import com.cts.supportservice.dto.request.UpdateTicketRequest;
import com.cts.supportservice.dto.response.TicketResponse;
import com.cts.supportservice.service.SupportTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/support/tickets")
@RequiredArgsConstructor
@Tag(name = "Support Tickets", description = "Support Ticket lifecycle management")
public class SupportTicketController {

    private final SupportTicketService ticketService;

    // ─── Subscriber endpoints ──────────────────────────────────────────────────

    @Operation(summary = "Subscriber raises a new ticket")
    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-Username") String username,
            @Valid @RequestBody CreateTicketRequest request) {
        log.info("POST /support/tickets by subscriber '{}'", username);
        return ResponseEntity.ok(ticketService.createTicket(userId, username, request));
    }

    @Operation(summary = "Subscriber views their own tickets")
    @GetMapping("/my")
    public ResponseEntity<List<TicketResponse>> getMyTickets(
            @RequestHeader("X-User-Id") Long userId) {
        log.info("GET /support/tickets/my for userId {}", userId);
        return ResponseEntity.ok(ticketService.getMyTickets(userId));
    }

    @Operation(summary = "Get a single ticket (subscriber sees own, admin/support see any)")
    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> getTicketById(
            @RequestHeader("X-User-Roles") String roles,
            @RequestHeader("X-User-Id") Long callerId,
            @PathVariable Long id) {
        TicketResponse ticket = ticketService.getTicketById(id);
        List<String> roleList = Arrays.asList(roles.split(","));
        boolean isPrivileged = roleList.contains("ADMIN") || roleList.contains("SUPPORT");
        if (!isPrivileged && !ticket.getUserId().equals(callerId)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(ticket);
    }

    // ─── Support agent endpoints ───────────────────────────────────────────────

    @Operation(summary = "Support agent views unassigned (OPEN) tickets")
    @GetMapping("/unassigned")
    public ResponseEntity<List<TicketResponse>> getUnassignedTickets(
            @RequestHeader("X-User-Roles") String roles) {
        if (!isSupport(roles)) return ResponseEntity.status(403).build();
        log.info("GET /support/tickets/unassigned (support)");
        return ResponseEntity.ok(ticketService.getUnassignedTickets());
    }

    @Operation(summary = "Support agent views tickets assigned to themselves")
    @GetMapping("/my-assigned")
    public ResponseEntity<List<TicketResponse>> getMyAssigned(
            @RequestHeader("X-User-Roles") String roles,
            @RequestHeader("X-User-Id") Long agentId) {
        if (!isSupport(roles)) return ResponseEntity.status(403).build();
        log.info("GET /support/tickets/my-assigned for agentId {}", agentId);
        return ResponseEntity.ok(ticketService.getMyAssignedTickets(agentId));
    }

    @Operation(summary = "Support agent takes ownership of a ticket")
    @PutMapping("/{id}/assign")
    public ResponseEntity<TicketResponse> assignTicket(
            @RequestHeader("X-User-Roles") String roles,
            @RequestHeader("X-User-Id") Long agentId,
            @RequestHeader("X-Username") String agentName,
            @PathVariable Long id) {
        if (!isSupport(roles)) return ResponseEntity.status(403).build();
        log.info("PUT /support/tickets/{}/assign by agent '{}'", id, agentName);
        return ResponseEntity.ok(ticketService.assignTicket(id, agentId, agentName));
    }

    @Operation(summary = "Support agent updates ticket status and notes")
    @PutMapping("/{id}/update")
    public ResponseEntity<TicketResponse> updateTicket(
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketRequest request) {
        if (!isSupport(roles)) return ResponseEntity.status(403).build();
        log.info("PUT /support/tickets/{}/update status={}", id, request.getStatus());
        return ResponseEntity.ok(ticketService.updateTicket(id, request));
    }

    // ─── Admin read-only endpoints ─────────────────────────────────────────────

    @Operation(summary = "Admin views all tickets (read-only oversight)")
    @GetMapping
    public ResponseEntity<List<TicketResponse>> getAllTickets(
            @RequestHeader("X-User-Roles") String roles) {
        if (!isAdmin(roles)) return ResponseEntity.status(403).build();
        log.info("GET /support/tickets (admin read-only)");
        return ResponseEntity.ok(ticketService.getAllTickets());
    }

    private boolean isAdmin(String roles)   { return Arrays.asList(roles.split(",")).contains("ADMIN"); }
    private boolean isSupport(String roles) { return Arrays.asList(roles.split(",")).contains("SUPPORT"); }
}
