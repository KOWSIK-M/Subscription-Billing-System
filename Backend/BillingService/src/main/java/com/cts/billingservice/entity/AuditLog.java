package com.cts.billingservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity

// Table : audit_logs : holds all the history
//invoices → audit_logs — one invoice generates multiple audit entries over its lifetime
@Table(name = "audit_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_type")
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    private String action;

    private String details;

    @Column(name = "performed_at", updatable = false)
    @Builder.Default
    private LocalDateTime performedAt = LocalDateTime.now();
}