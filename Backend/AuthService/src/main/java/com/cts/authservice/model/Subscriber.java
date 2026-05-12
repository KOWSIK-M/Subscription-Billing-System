package com.cts.authservice.model;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "subscribers")
@SQLRestriction("deleted = false")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @SuperBuilder
public class Subscriber extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private Users user;

    // ---- Contact Info ----
    @Column(length = 20)
    private String phone;

    @Column(name = "company_name")
    private String companyName;

    // ---- Billing Address ----
    @Column(name = "billing_address")
    private String billingAddress;

    private String city;

    private String state;

    private String country;

    @Column(name = "zip_code", length = 20)
    private String zipCode;

    // ---- Preferences ----
    @Column(length = 10)
    @Builder.Default
    private String currency = "INR";

    @Column(length = 50)
    @Builder.Default
    private String timezone = "UTC";
}
