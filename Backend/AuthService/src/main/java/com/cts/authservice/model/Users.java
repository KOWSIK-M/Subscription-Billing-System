package com.cts.authservice.model;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLRestriction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


/* @SQLRestriction("deleted = false") : 
 *  Every time Hibernate generates a SELECT query for the annotated entity
 *   (including findAll(), findById(), and lazy-loaded associations),
 *    it appends AND deleted = false to the query.
 *  */


@Entity
@Table(name="users")
@SQLRestriction("deleted = false") // all JPA queries automatically skip soft-deleted users.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Users extends BaseEntity{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(unique = true, nullable = false)
	private String username;
	
	@Column(unique = true, nullable = false)
	private String email;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

	@Column(nullable = false)
	private String password;
	
	@Column(nullable = false)
	@Builder.Default
	private String status = "ACTIVE";
	
	@ManyToMany(fetch = FetchType.EAGER)
	@JoinTable(
			name = "user_roles",
			joinColumns = @JoinColumn(name = "user_id"),
			inverseJoinColumns = @JoinColumn(name = "role_id")
	)
	@Builder.Default
	private Set<Role> roles = new HashSet<>();
}


