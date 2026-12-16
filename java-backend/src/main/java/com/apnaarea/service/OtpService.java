package com.apnaarea.service;

import com.apnaarea.domain.OtpPurpose;
import com.apnaarea.domain.OtpToken;

public interface OtpService {
    /**
     * Generates a 6-digit OTP, stores it hashed with 10 min expiry, and enforces 60s cooldown.
     * Returns the plain OTP for email/console logging.
     */
    String generateAndStoreOtp(String email, OtpPurpose purpose);

    /**
     * Verifies the OTP using constant-time comparison.
     * Returns true if valid and not consumed/expired; invalidates on max 5 attempts.
     */
    boolean verifyOtp(String email, String plainOtp, OtpPurpose purpose);

    /**
     * Marks the OTP as consumed after successful verification.
     */
    void consumeOtp(String email, OtpPurpose purpose);

    /**
     * Invalidates all unconsumed OTPs for an email+purpose (used before sending new OTP).
     */
    void invalidateUnconsumedOtps(String email, OtpPurpose purpose);

    /**
     * Cleans up expired OTPs (useful for maintenance).
     */
    void cleanupExpiredOtps();
}
