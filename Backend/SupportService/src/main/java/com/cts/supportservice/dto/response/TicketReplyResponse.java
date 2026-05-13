package com.cts.supportservice.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketReplyResponse {
    private Long id;
    private Long ticketId;
    private Long authorId;
    private String authorName;
    private String authorRole;  // "SUPPORT" | "SUBSCRIBER"
    private String message;
    private boolean internal;
    private LocalDateTime createdAt;
}
