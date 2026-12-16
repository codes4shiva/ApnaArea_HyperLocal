package com.apnaarea.component;

import com.apnaarea.security.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    private RateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new RateLimiter();
    }

    @Test
    void testRegisterEmailLimit() {
        String email = "test@example.com";

        // First 3 requests should succeed
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email));
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email));
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email));

        // 4th request should fail (limit is 3 per 10 minutes)
        assertFalse(rateLimiter.tryConsumeRegisterEmail(email));
        assertFalse(rateLimiter.tryConsumeRegisterEmail(email));
    }

    @Test
    void testRegisterIpLimit() {
        String ip = "192.168.1.1";

        // First 10 requests should succeed
        for (int i = 0; i < 10; i++) {
            assertTrue(rateLimiter.tryConsumeRegisterIp(ip));
        }

        // 11th request should fail (limit is 10 per hour)
        assertFalse(rateLimiter.tryConsumeRegisterIp(ip));
    }

    @Test
    void testVerifyOtpLimit() {
        String email = "test@example.com";

        // First 5 requests should succeed
        assertTrue(rateLimiter.tryConsumeVerifyOtpEmail(email));
        assertTrue(rateLimiter.tryConsumeVerifyOtpEmail(email));
        assertTrue(rateLimiter.tryConsumeVerifyOtpEmail(email));
        assertTrue(rateLimiter.tryConsumeVerifyOtpEmail(email));
        assertTrue(rateLimiter.tryConsumeVerifyOtpEmail(email));

        // 6th request should fail (limit is 5 per 10 minutes)
        assertFalse(rateLimiter.tryConsumeVerifyOtpEmail(email));
    }

    @Test
    void testLoginLimit() {
        String email = "test@example.com";
        String ip = "192.168.1.1";

        // First 5 requests should succeed
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimiter.tryConsumeLoginFailure(email, ip));
        }

        // 6th request should fail (limit is 5 per 15 minutes)
        assertFalse(rateLimiter.tryConsumeLoginFailure(email, ip));
    }

    @Test
    void testGeneralApiLimit() {
        String ip = "192.168.1.1";

        // First 120 requests should succeed
        for (int i = 0; i < 120; i++) {
            assertTrue(rateLimiter.tryConsumeApiIp(ip));
        }

        // 121st request should fail (limit is 120 per minute)
        assertFalse(rateLimiter.tryConsumeApiIp(ip));
    }

    @Test
    void testDifferentEmails() {
        String email1 = "test1@example.com";
        String email2 = "test2@example.com";

        // Both emails should have independent limits
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email1));
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email2));

        // Fill email1's limit (3 total per email)
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email1));
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email1));
        // email1 is now at 3 (limit reached)
        assertFalse(rateLimiter.tryConsumeRegisterEmail(email1));

        // email2 should still have 2 more requests available (started at 1, limit is 3)
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email2));
        assertTrue(rateLimiter.tryConsumeRegisterEmail(email2));
        assertFalse(rateLimiter.tryConsumeRegisterEmail(email2));
    }

    @Test
    void testDifferentIps() {
        String ip1 = "192.168.1.1";
        String ip2 = "192.168.1.2";

        // Both IPs should have independent limits
        assertTrue(rateLimiter.tryConsumeRegisterIp(ip1));
        assertTrue(rateLimiter.tryConsumeRegisterIp(ip2));

        // Fill ip1's limit
        for (int i = 0; i < 9; i++) {
            assertTrue(rateLimiter.tryConsumeRegisterIp(ip1));
        }
        assertFalse(rateLimiter.tryConsumeRegisterIp(ip1));

        // ip2 should still have requests available
        assertTrue(rateLimiter.tryConsumeRegisterIp(ip2));
    }

    @Test
    void testForgotPasswordLimit() {
        String email = "test@example.com";

        // First 3 requests should succeed
        assertTrue(rateLimiter.tryConsumeForgotPasswordEmail(email));
        assertTrue(rateLimiter.tryConsumeForgotPasswordEmail(email));
        assertTrue(rateLimiter.tryConsumeForgotPasswordEmail(email));

        // 4th request should fail
        assertFalse(rateLimiter.tryConsumeForgotPasswordEmail(email));
    }

    @Test
    void testResendOtpLimit() {
        String email = "test@example.com";

        // First 3 requests should succeed
        assertTrue(rateLimiter.tryConsumeResendOtpEmail(email));
        assertTrue(rateLimiter.tryConsumeResendOtpEmail(email));
        assertTrue(rateLimiter.tryConsumeResendOtpEmail(email));

        // 4th request should fail
        assertFalse(rateLimiter.tryConsumeResendOtpEmail(email));
    }
}
