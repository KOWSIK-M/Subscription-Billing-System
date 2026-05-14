package com.cts.supportservice.repository;

import com.cts.supportservice.model.SupportTicket;
import com.cts.supportservice.model.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    List<SupportTicket> findByUserId(Long userId);

    List<SupportTicket> findByStatus(TicketStatus status);

    List<SupportTicket> findByAssignedAgentId(Long agentId);

    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    /** Used to guarantee unique ticket numbers even after manual DB deletes. */
    boolean existsByTicketNumber(String ticketNumber);

    /**
     * Counts how many ACTIVE (non-terminal) tickets an agent currently holds.
     * Used during auto-assignment to pick the least-busy agent.
     */
    long countByAssignedAgentIdAndStatusNotIn(Long agentId, List<TicketStatus> statuses);

    /** Returns the highest numeric ID ever inserted — safer than count() for numbering. */
    @Query("SELECT MAX(t.id) FROM SupportTicket t")
    Long findMaxId();
}
