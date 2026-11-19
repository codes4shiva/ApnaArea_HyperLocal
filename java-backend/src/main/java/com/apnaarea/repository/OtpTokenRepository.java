package com.apnaarea.repository;

import com.apnaarea.domain.OtpToken;
import com.apnaarea.domain.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OtpTokenRepository extends JpaRepository<OtpToken, UUID> {
    List<OtpToken> findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(String email, OtpPurpose purpose, Instant now);
    List<OtpToken> findByExpiresAtBefore(Instant now);
}
