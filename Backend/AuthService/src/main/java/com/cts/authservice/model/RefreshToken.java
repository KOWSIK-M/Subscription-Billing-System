package com.cts.authservice.model;

import java.time.Instant;

import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLRestriction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


/*
 *  Only access tokens are JWTs, Refresh Tokens are opaque strings
 *  to look up in db.
 */

@Entity
@Table(name = "refresh_tokens")
@SQLRestriction("deleted = false")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @SuperBuilder
public class RefreshToken extends BaseEntity{
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(nullable = false, unique = true)
	private String token;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private Users user;
	
	@Column(name = "expiry_date", nullable = false)
	private Instant expiryDate;
	
	@Column(nullable = false)
	@Builder.Default
	private boolean revoked = false;
	
	public boolean isExpired() {
		return Instant.now().isAfter(this.expiryDate);
	}
}

