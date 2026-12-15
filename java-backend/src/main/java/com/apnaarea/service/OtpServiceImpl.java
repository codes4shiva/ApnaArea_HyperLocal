package com.apnaarea.service;

import com.apnaarea.domain.OtpPurpose;
import com.apnaarea.domain.OtpToken;
import com.apnaarea.repository.OtpTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class OtpServiceImpl implements OtpService {

    private final OtpTokenRepository otpTokenRepository;

    @Value("${app.otp.log-to-console:false}")
    private boolean logOtpToConsole;

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;
    private static final int COOLDOWN_SECONDS = 60;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    public String generateAndStoreOtp(String email, OtpPurpose purpose) {
        // Enforce 60s cooldown: check for recent unconsumed OTPs
        Instant cooldownThreshold = Instant.now().minusSeconds(COOLDOWN_SECONDS);
        List<OtpToken> recentOtps = otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            email.toLowerCase(), purpose, cooldownThreshold);

        if (!recentOtps.isEmpty()) {
            throw new IllegalStateException("OTP was recently sent. Please wait before requesting a new one.");
        }

        // Invalidate older unconsumed OTPs for this email+purpose
        invalidateUnconsumedOtps(email, purpose);

        // Generate 6-digit OTP
        int otpValue = 100000 + SECURE_RANDOM.nextInt(900000);
        String plainOtp = String.valueOf(otpValue);
        String otpHash = hashOtp(plainOtp);

        // Store with 10 min expiry
        OtpToken otpToken = OtpToken.builder()
            .email(email.toLowerCase())
            .otpHash(otpHash)
            .purpose(purpose)
            .expiresAt(Instant.now().plusSeconds(OTP_EXPIRY_MINUTES * 60))
            .attempts(0)
            .consumed(false)
            .build();

        otpTokenRepository.save(otpToken);

        // Log OTP if console logging is enabled (for local testing)
        if (logOtpToConsole) {
            log.info("OTP generated for {}: {} (purpose: {})", email, plainOtp, purpose);
        }

        return plainOtp;
    }

    @Override
    public boolean verifyOtp(String email, String plainOtp, OtpPurpose purpose) {
        email = email.toLowerCase();

        List<OtpToken> otps = otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            email, purpose, Instant.now());

        if (otps.isEmpty()) {
            return false;
        }

        OtpToken otpToken = otps.get(0); // Should be only one valid OTP per email+purpose

        // Check if max attempts reached
        if (otpToken.getAttempts() >= MAX_ATTEMPTS) {
            otpToken.setConsumed(true);
            otpTokenRepository.save(otpToken);
            return false;
        }

        // Constant-time comparison
        String providedHash = hashOtp(plainOtp);
        boolean isValid = MessageDigest.isEqual(
            providedHash.getBytes(),
            otpToken.getOtpHash().getBytes()
        );

        if (!isValid) {
            otpToken.setAttempts(otpToken.getAttempts() + 1);
            otpTokenRepository.save(otpToken);
            return false;
        }

        // OTP is valid
        return true;
    }

    @Override
    public void consumeOtp(String email, OtpPurpose purpose) {
        email = email.toLowerCase();

        List<OtpToken> otps = otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            email, purpose, Instant.now());

        if (!otps.isEmpty()) {
            OtpToken otpToken = otps.get(0);
            otpToken.setConsumed(true);
            otpTokenRepository.save(otpToken);
        }
    }

    @Override
    public void invalidateUnconsumedOtps(String email, OtpPurpose purpose) {
        email = email.toLowerCase();

        List<OtpToken> otps = otpTokenRepository.findByEmailAndPurposeAndConsumedFalseAndExpiresAtAfter(
            email, purpose, Instant.now());

        for (OtpToken otp : otps) {
            otp.setConsumed(true);
            otpTokenRepository.save(otp);
        }
    }

    @Override
    public void cleanupExpiredOtps() {
        List<OtpToken> expiredOtps = otpTokenRepository.findByExpiresAtBefore(Instant.now());
        otpTokenRepository.deleteAll(expiredOtps);
    }

    private String hashOtp(String otp) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(otp.getBytes());
            return bytesToHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
