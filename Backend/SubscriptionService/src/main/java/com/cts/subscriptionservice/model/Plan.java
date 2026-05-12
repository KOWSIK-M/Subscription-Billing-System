package com.cts.subscriptionservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Plan {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "plan_id")
	private long id;
	
	@Column( nullable = false, length = 255)
	private String name;
	
	@Column( nullable = false)
	private double price;
	
	@Column(name = "billing_cycle")
	@Enumerated(EnumType.STRING)
	private BillingCycle billingCycle;
	
	@Enumerated(EnumType.STRING)
	private Category category;
	
	@Enumerated(EnumType.STRING)
	private Tier tier;
	
	private boolean active = true;

	@Column(nullable = false)
	private String data;

	@Column(nullable = false)
	private String speed;

	@Column
	private String maxDevices;

	@Column(nullable = false)
	private boolean ottSupport = false;
}
