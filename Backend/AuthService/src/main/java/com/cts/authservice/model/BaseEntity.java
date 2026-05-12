package com.cts.authservice.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

@MappedSuperclass //jpa includes these fields in every child table
@EntityListeners(AuditingEntityListener.class) // enables automatic auditing ( fills @CreatedDate, @LastModifiedDate, @CreatedBy, @LastModifiedBy automatically)
@Getter @Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public abstract class BaseEntity {

	@CreatedDate
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;
	// since these are audit fields, updation must not be done by anyone
	
	@LastModifiedDate
	@Column(name = "updated_at")
	private LocalDateTime updatedAt;
	
	@CreatedBy
	@Column(name="created_by", updatable = false)
	private String createdBy;
	
	@LastModifiedBy
	@Column(name = "updated_by")
	private String updatedBy;
	
	// Soft Delete fields 
	
	@Column(nullable = false)
	private boolean deleted = false;
	
	@Column(name = "deleted_at")
	private LocalDateTime deletedAt;
	
	@Column(name = "deleted_by")
	private String deletedBy;
	
	public void softDelete(String deletedByUser) {
		this.deleted = true;
		this.deletedAt = LocalDateTime.now();
		this.deletedBy = deletedByUser;
	}
	
	public void restore() {
		this.deleted = false;
		this.deletedAt = null;
		this.deletedBy = null;
	}
}
