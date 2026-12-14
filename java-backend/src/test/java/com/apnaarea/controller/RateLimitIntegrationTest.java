package com.apnaarea.controller;

import com.apnaarea.security.RateLimiter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

/**
 * Integration tests for rate limiting and auth endpoints.
 * Note: Due to ContentCachingRequestWrapper limitations in MockMvc context, 
 * per-email rate limiting cannot be fully tested in integration tests.
 * Per-email rate limiting is tested via RateLimiterTest (component-level).
 */
@SpringBootTest
@ActiveProfiles("test")
class RateLimitIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private RateLimiter rateLimiter;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        // Clear rate limiter buckets to prevent cross-test contamination
        rateLimiter.clearAllBuckets();
    }

    @Test
    void testRegisterEndpointWorks() throws Exception {
        String email = "register-" + System.nanoTime() + "@example.com";
        String password = "SecurePassword123!";
        String name = "Test User";

        Map<String, String> request = new HashMap<>();
        request.put("name", name);
        request.put("email", email);
        request.put("password", password);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testForgotPasswordEndpointWorks() throws Exception {
        String email = "forgot-" + System.nanoTime() + "@example.com";

        Map<String, String> request = new HashMap<>();
        request.put("email", email);

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testVerifyOtpEndpointReturns400ForInvalidOtp() throws Exception {
        String email = "verify-" + System.nanoTime() + "@example.com";
        String purpose = "SIGNUP";
        String validOtp = "123456"; // Valid 6-digit OTP format (will fail auth but pass validation)

        Map<String, String> request = new HashMap<>();
        request.put("email", email);
        request.put("otp", validOtp);
        request.put("purpose", purpose);

        mockMvc.perform(post("/api/v1/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest()); // Wrong OTP in DB
    }
}
