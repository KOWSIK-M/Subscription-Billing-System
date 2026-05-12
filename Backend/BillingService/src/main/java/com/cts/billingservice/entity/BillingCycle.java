package com.cts.billingservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity

//Table billing_cycles: one invoice can be referenced by one billing cycle.
@Table(name = "billing_cycles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillingCycle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subscription_id", nullable = false)
    private Long subscriptionId;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private CycleStatus status = CycleStatus.INITIATED;

    @Column(name = "triggered_at", updatable = false)
    @Builder.Default
    private LocalDateTime triggeredAt = LocalDateTime.now();

    public enum CycleStatus {
        INITIATED, COMPLETED, FAILED
    }
}