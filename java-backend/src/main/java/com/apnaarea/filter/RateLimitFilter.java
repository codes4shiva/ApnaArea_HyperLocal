package com.apnaarea.filter;

import com.apnaarea.exception.RateLimitExceededException;
import com.apnaarea.security.RateLimiter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;
import java.util.Map;

@Component
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final ObjectMapper objectMapper;

    @Value("${server.forward-headers-strategy:FRAMEWORK}")
    private String forwardHeadersStrategy;

    @Autowired
    public RateLimitFilter(RateLimiter rateLimiter, ObjectMapper objectMapper) {
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {

        String clientIp = extractClientIp(request);
        String path = request.getRequestURI();
        String method = request.getMethod();

        // Apply endpoint-specific rate limits
        try {
            if (isRegisterEndpoint(path, method)) {
                // GET email from request body (POST)
                String email = extractEmailFromBody(request);
                if (email != null) {
                    if (!rateLimiter.tryConsumeRegisterEmail(email)) {
                        throw new RateLimitExceededException(600); // 10 minutes
                    }
                }
                if (!rateLimiter.tryConsumeRegisterIp(clientIp)) {
                    throw new RateLimitExceededException(3600); // 1 hour
                }
            } else if (isForgotPasswordEndpoint(path, method)) {
                String email = extractEmailFromBody(request);
                if (email != null) {
                    if (!rateLimiter.tryConsumeForgotPasswordEmail(email)) {
                        throw new RateLimitExceededException(600); // 10 minutes
                    }
                }
                if (!rateLimiter.tryConsumeRegisterIp(clientIp)) {
                    throw new RateLimitExceededException(3600); // 1 hour
                }
            } else if (isResendOtpEndpoint(path, method)) {
                String email = extractEmailFromBody(request);
                if (email != null) {
                    if (!rateLimiter.tryConsumeResendOtpEmail(email)) {
                        throw new RateLimitExceededException(600); // 10 minutes
                    }
                }
                if (!rateLimiter.tryConsumeRegisterIp(clientIp)) {
                    throw new RateLimitExceededException(3600); // 1 hour
                }
            } else if (isVerifyOtpEndpoint(path, method)) {
                String email = extractEmailFromBody(request);
                if (email != null) {
                    if (!rateLimiter.tryConsumeVerifyOtpEmail(email)) {
                        throw new RateLimitExceededException(600); // 10 minutes
                    }
                }
            } else if (isLoginEndpoint(path, method)) {
                String email = extractEmailFromBody(request);
                if (email != null) {
                    if (!rateLimiter.tryConsumeLoginFailure(email, clientIp)) {
                        throw new RateLimitExceededException(900); // 15 minutes
                    }
                }
            }

            // Apply general API rate limit to all requests
            if (!rateLimiter.tryConsumeApiIp(clientIp)) {
                throw new RateLimitExceededException(60); // 1 minute
            }

            filterChain.doFilter(request, response);
        } catch (RateLimitExceededException e) {
            response.setStatus(429); // HttpServletResponse.SC_TOO_MANY_REQUESTS
            response.setHeader("Retry-After", String.valueOf(e.getRetryAfterSeconds()));
            response.setContentType("application/json");
            response.getWriter().write(
                "{\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded\",\"timestamp\":\""
                    + java.time.Instant.now() + "\",\"path\":\"" + path + "\"}"
            );
        }
    }

    /**
     * Extract email from JSON request body
     */
    private String extractEmailFromBody(HttpServletRequest request) {
        try {
            // Request should already be wrapped in ContentCachingRequestWrapper by ContentCachingFilterWrapper
            if (!(request instanceof ContentCachingRequestWrapper)) {
                return null;
            }

            byte[] body = ((ContentCachingRequestWrapper) request).getContentAsByteArray();
            if (body.length == 0) {
                return null;
            }

            Map<String, Object> jsonMap = objectMapper.readValue(body, Map.class);
            Object email = jsonMap.get("email");
            return email != null ? email.toString().trim().toLowerCase() : null;
        } catch (Exception e) {
            // Silently ignore - email extraction failed, rate limit won't apply to this request
            return null;
        }
    }

    /**
     * Extract client IP from request, honoring X-Forwarded-For header
     * when server.forward-headers-strategy is configured.
     */
    private String extractClientIp(HttpServletRequest request) {
        // Check if forward-headers-strategy is enabled
        boolean forwardHeadersEnabled = isForwardHeadersStrategyEnabled();

        if (forwardHeadersEnabled) {
            String xForwardedFor = request.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                // X-Forwarded-For can contain multiple IPs; use the first one
                return xForwardedFor.split(",")[0].trim();
            }
        }

        // Fallback to request remote address
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null ? remoteAddr : "unknown";
    }

    private boolean isForwardHeadersStrategyEnabled() {
        // Check if server.forward-headers-strategy is not NONE
        return !forwardHeadersStrategy.equalsIgnoreCase("NONE");
    }

    private boolean isRegisterEndpoint(String path, String method) {
        return "POST".equals(method) && path.endsWith("/auth/register");
    }

    private boolean isForgotPasswordEndpoint(String path, String method) {
        return "POST".equals(method) && path.endsWith("/auth/forgot-password");
    }

    private boolean isResendOtpEndpoint(String path, String method) {
        return "POST".equals(method) && path.endsWith("/auth/resend-otp");
    }

    private boolean isVerifyOtpEndpoint(String path, String method) {
        return "POST".equals(method) && path.endsWith("/auth/verify-otp");
    }

    private boolean isLoginEndpoint(String path, String method) {
        return "POST".equals(method) && path.endsWith("/auth/login");
    }
}
