package com.cts.supportservice.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_replies")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketReply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ticketId;

    @Column(nullable = false)
    private Long authorId;

    @Column(nullable = false)
    private String authorName;

    /**
     * "SUPPORT" | "SUBSCRIBER"
     * Used on the frontend to determine message bubble direction/colour.
     */
    @Column(nullable = false)
    private String authorRole;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    /**
     * Internal notes are visible only to support agents, never to the subscriber.
     */
    @Column(nullable = false)
    private boolean internal;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
