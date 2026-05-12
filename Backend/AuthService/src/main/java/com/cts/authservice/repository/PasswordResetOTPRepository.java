package com.cts.authservice.repository;

import com.cts.authservice.model.PasswordResetOTP;
import com.cts.authservice.model.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PasswordResetOTPRepository extends JpaRepository<PasswordResetOTP, Long> {
    Optional<PasswordResetOTP> findByOtp(String otp);

    Optional<PasswordResetOTP> findFirstByUserAndVerifiedFalseOrderByCreatedAtDesc(Users user);

    Optional<PasswordResetOTP> findFirstByUserAndVerifiedTrueOrderByCreatedAtDesc(Users user);

    Optional<PasswordResetOTP> findFirstByUserOrderByCreatedAtDesc(Users user);

    @Query("SELECT o FROM PasswordResetOTP o WHERE o.expiryDate < :now AND o.deleted = false")
    List<PasswordResetOTP> findExpiredOtps(@Param("now") Instant now);

    Optional<PasswordResetOTP> findFirstByUserAndVerifiedTrueAndExpiryDateAfterOrderByCreatedAtDesc(Users user, Instant now);
}

