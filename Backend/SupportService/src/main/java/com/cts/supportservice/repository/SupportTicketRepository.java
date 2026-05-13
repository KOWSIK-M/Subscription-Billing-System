package com.cts.supportservice.repository;

import com.cts.supportservice.model.SupportTicket;
import com.cts.supportservice.model.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
    List<SupportTicket> findByUserId(Long userId);
    List<SupportTicket> findByStatus(TicketStatus status);
    List<SupportTicket> findByAssignedAgentId(Long agentId);
    List<SupportTicket> findAllByOrderByCreatedAtDesc();
}
