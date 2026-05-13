package com.cts.supportservice.dto.response;

import com.cts.supportservice.model.TicketCategory;
import com.cts.supportservice.model.TicketStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketResponse {
    private Long id;
    private String ticketNumber;
    private Long userId;
    private String username;
    private TicketCategory category;
    private String subject;
    private String description;
    private TicketStatus status;
    private Long assignedAgentId;
    private String assignedAgentName;
    private String agentNotes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** Full conversation thread — populated when a single ticket is fetched. */
    private List<TicketReplyResponse> replies;
}
