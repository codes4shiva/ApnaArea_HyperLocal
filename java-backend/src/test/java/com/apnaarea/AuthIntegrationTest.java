package com.apnaarea;

import com.apnaarea.dto.AuthDtos;
import com.apnaarea.repository.UserRepository;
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

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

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
        userRepository.deleteAll();
    }

    @Test
    void testRegisterEndpoint() throws Exception {
        String email = "testuser-" + System.nanoTime() + "@example.com";
        String password = "SecurePassword123!";
        String name = "Test User";

        AuthDtos.RegisterRequest registerRequest = AuthDtos.RegisterRequest.builder()
            .email(email)
            .password(password)
            .name(name)
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(registerRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message", notNullValue()));
    }

    @Test
    void testRegisterWithInvalidEmail() throws Exception {
        AuthDtos.RegisterRequest request = AuthDtos.RegisterRequest.builder()
            .email("not-an-email")
            .password("SecurePassword123!")
            .name("Test User")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testRegisterWithShortPassword() throws Exception {
        AuthDtos.RegisterRequest request = AuthDtos.RegisterRequest.builder()
            .email("test-" + System.nanoTime() + "@example.com")
            .password("short")
            .name("Test User")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testForgotPasswordGenericResponse() throws Exception {
        // Should return 200 even if user doesn't exist (no user enumeration)
        AuthDtos.ForgotPasswordRequest request = AuthDtos.ForgotPasswordRequest.builder()
            .email("nonexistent-" + System.nanoTime() + "@example.com")
            .build();

        mockMvc.perform(post("/api/v1/auth/forgot-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message", notNullValue()));
    }
}
