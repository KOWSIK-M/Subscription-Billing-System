package com.cts.billingservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity

//Table : invoices is created to store:
//amount decimal(12,2)
//created_at datetime(6)
//currency varchar(10)
//due_date date
//invoice_number varchar(255)
//status enum('FAILED','PAID','PENDING')
//subscription_id bigint
//user_id  bigint

//one invoice has 2 or more line items (plan + tax). If the invoice is deleted, all its line items are deleted too (cascade).
@Table(name = "invoices")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_number", unique = true, nullable = false)
    private String invoiceNumber;

    @Column(name = "subscription_id", nullable = false)
    private Long subscriptionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 10)
    @Builder.Default
    private String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private InvoiceStatus status = InvoiceStatus.PENDING;

    @Column(name = "due_date")
    private LocalDate dueDate;

    /** Populated for new-subscription invoices (subscriptionId=0) so the callback knows what plan to activate. */
    @Column(name = "plan_id")
    private Long planId;

    @Column(name = "activation_mode", length = 20)
    private String activationMode;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    private List<InvoiceLineItem> lineItems = new ArrayList<>();

    public enum InvoiceStatus {
        PENDING, PAID, FAILED
    }
}
