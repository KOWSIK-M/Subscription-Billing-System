package com.cts.supportservice.repository;

import com.cts.supportservice.model.TicketReply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketReplyRepository extends JpaRepository<TicketReply, Long> {
    List<TicketReply> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    /** Support agents can see all replies; subscribers only see non-internal ones. */
    List<TicketReply> findByTicketIdAndInternalFalseOrderByCreatedAtAsc(Long ticketId);
}
