package com.apnaarea.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
public class RateLimiter {

    // Cache for rate limiter buckets
    private final Cache<String, Bucket> cache;

    public RateLimiter() {
        this.cache = Caffeine.newBuilder()
            .expireAfterAccess(1, TimeUnit.HOURS)
            .maximumSize(100000)
            .build();
    }

    /**
     * Rate limit: 3 requests per 10 minutes
     */
    public boolean tryConsumeRegisterEmail(String email) {
        String key = "register:email:" + email;
        return tryConsume(key, 3, 10, TimeUnit.MINUTES);
    }

    /**
     * Rate limit: 10 requests per hour per IP
     */
    public boolean tryConsumeRegisterIp(String ip) {
        String key = "register:ip:" + ip;
        return tryConsume(key, 10, 1, TimeUnit.HOURS);
    }

    /**
     * Rate limit: 5 requests per 10 minutes per email (OTP verification)
     */
    public boolean tryConsumeVerifyOtpEmail(String email) {
        String key = "verify:email:" + email;
        return tryConsume(key, 5, 10, TimeUnit.MINUTES);
    }

    /**
     * Rate limit: 5 failed login attempts per 15 minutes per email+IP
     */
    public boolean tryConsumeLoginFailure(String email, String ip) {
        String key = "login:failure:" + email + ":" + ip;
        return tryConsume(key, 5, 15, TimeUnit.MINUTES);
    }

    /**
     * Reset login failure counter on successful login
     */
    public void resetLoginFailure(String email, String ip) {
        String key = "login:failure:" + email + ":" + ip;
        cache.invalidate(key);
    }

    /**
     * Rate limit: 120 requests per minute per IP (general API traffic)
     */
    public boolean tryConsumeApiIp(String ip) {
        String key = "api:ip:" + ip;
        return tryConsume(key, 120, 1, TimeUnit.MINUTES);
    }

    /**
     * Rate limit: 3 requests per 10 minutes per email (forgot password)
     */
    public boolean tryConsumeForgotPasswordEmail(String email) {
        String key = "forgot:email:" + email;
        return tryConsume(key, 3, 10, TimeUnit.MINUTES);
    }

    /**
     * Rate limit: 3 requests per 10 minutes per email (resend OTP)
     */
    public boolean tryConsumeResendOtpEmail(String email) {
        String key = "resend:email:" + email;
        return tryConsume(key, 3, 10, TimeUnit.MINUTES);
    }

    /**
     * Generic rate limit check
     */
    private boolean tryConsume(String key, long capacity, long duration, TimeUnit unit) {
        Bucket bucket = cache.get(key, k -> createBucket(capacity, duration, unit));
        return bucket.tryConsume(1);
    }

    /**
     * Create a new bucket with specified capacity and refill duration
     */
    private Bucket createBucket(long capacity, long duration, TimeUnit unit) {
        Bandwidth bandwidth = Bandwidth.classic(capacity, Refill.intervally(capacity, Duration.ofMillis(unit.toMillis(duration))));
        return Bucket.builder().addLimit(bandwidth).build();
    }

    /**
     * Get remaining tokens for a key (useful for Retry-After header)
     */
    public long getRemainingTokens(String key) {
        Bucket bucket = cache.getIfPresent(key);
        if (bucket == null) {
            return -1; // Key not found
        }
        return bucket.getAvailableTokens();
    }

    /**
     * Clear all cached buckets (test helper)
     */
    public void clearAllBuckets() {
        cache.invalidateAll();
    }
}
