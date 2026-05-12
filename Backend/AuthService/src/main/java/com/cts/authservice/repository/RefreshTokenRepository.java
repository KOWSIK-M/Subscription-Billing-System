package com.cts.authservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.cts.authservice.model.RefreshToken;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long>{
	
	Optional<RefreshToken> findByToken(String token);
	

	@Modifying // indicates a repo performs db modification (insert,update,delete,ddl) rather than a select method
	@Query("UPDATE RefreshToken rt set rt.revoked = true where rt.user.id = :userId and rt.revoked = false")
	void revokeAllByUserId(Long userId);
}
