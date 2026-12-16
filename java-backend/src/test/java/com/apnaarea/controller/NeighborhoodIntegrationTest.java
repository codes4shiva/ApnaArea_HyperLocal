package com.apnaarea.controller;

import com.apnaarea.domain.User;
import com.apnaarea.domain.UserRole;
import com.apnaarea.repository.MembershipRepository;
import com.apnaarea.repository.NeighborhoodRepository;
import com.apnaarea.repository.UserRepository;
import com.apnaarea.security.RateLimiter;
import com.apnaarea.service.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class NeighborhoodIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private NeighborhoodRepository neighborhoodRepository;
    @Autowired private MembershipRepository membershipRepository;
    @Autowired private JwtTokenService jwtTokenService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RateLimiter rateLimiter;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String tokenA; // user A's JWT
    private String tokenB; // user B's JWT

    @BeforeEach
    void setUp() {
        // apply(springSecurity()) activates the security filter chain in MockMvc so that
        // BearerTokenAuthenticationFilter decodes JWTs and Authentication is non-null in controllers.
        mockMvc = webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        rateLimiter.clearAllBuckets();

        membershipRepository.deleteAll();
        neighborhoodRepository.deleteAll();
        userRepository.deleteAll();

        User userA = userRepository.save(User.builder()
                .name("Alice")
                .email("alice-" + System.nanoTime() + "@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .emailVerified(true)
                .role(UserRole.USER)
                .build());

        User userB = userRepository.save(User.builder()
                .name("Bob")
                .email("bob-" + System.nanoTime() + "@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .emailVerified(true)
                .role(UserRole.USER)
                .build());

        tokenA = jwtTokenService.generateAccessToken(userA);
        tokenB = jwtTokenService.generateAccessToken(userB);
    }

    // ── create neighborhood ──────────────────────────────────────────────────

    @Test
    void createNeighborhood_success_returns201AndModeratorMembership() throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("name", "Green Park");
        body.put("description", "A great locality");
        body.put("pincode", "110016");

        mockMvc.perform(post("/api/v1/neighborhoods")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("Green Park")))
                .andExpect(jsonPath("$.pincode", is("110016")))
                .andExpect(jsonPath("$.memberCount", is(1)));
    }

    @Test
    void createNeighborhood_missingName_returns400() throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("description", "No name provided");

        mockMvc.perform(post("/api/v1/neighborhoods")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createNeighborhood_invalidPincode_returns400() throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("name", "Bad Pincode Area");
        body.put("pincode", "0ABCDE");

        mockMvc.perform(post("/api/v1/neighborhoods")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createNeighborhood_unauthenticated_returns401() throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("name", "No Auth");

        // No Authorization header → security filter returns 401 before controller is reached
        mockMvc.perform(post("/api/v1/neighborhoods")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    // ── list neighborhoods (public GET — no token required) ──────────────────

    @Test
    void listNeighborhoods_emptyDb_returnsEmptyArray() throws Exception {
        // GET /api/v1/neighborhoods is permit-all; no token needed
        mockMvc.perform(get("/api/v1/neighborhoods"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listNeighborhoods_filterByPincode_returnsMatch() throws Exception {
        createTestNeighborhood(tokenA, "Green Park", "110016");
        createTestNeighborhood(tokenA, "Bandra West", "400050");

        mockMvc.perform(get("/api/v1/neighborhoods?pincode=110016"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Green Park")));
    }

    @Test
    void listNeighborhoods_filterByQ_returnsNameMatch() throws Exception {
        createTestNeighborhood(tokenA, "Green Park", "110016");
        createTestNeighborhood(tokenA, "Lajpat Nagar", "110024");

        mockMvc.perform(get("/api/v1/neighborhoods?q=green"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Green Park")));
    }

    // ── get neighborhood (public GET — no token required) ────────────────────

    @Test
    void getNeighborhood_unknownId_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/neighborhoods/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isBadRequest());
    }

    // ── join ─────────────────────────────────────────────────────────────────

    @Test
    void joinNeighborhood_success_returns201() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Vasant Vihar", "110057");

        mockMvc.perform(post("/api/v1/neighborhoods/" + neighborhoodId + "/join")
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.neighborhoodId", is(neighborhoodId)))
                .andExpect(jsonPath("$.role", is("RESIDENT")));
    }

    @Test
    void joinNeighborhood_duplicate_returns409() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Vasant Vihar", "110057");

        // tokenA is already the MODERATOR (auto-joined at creation)
        mockMvc.perform(post("/api/v1/neighborhoods/" + neighborhoodId + "/join")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict());
    }

    @Test
    void joinNeighborhood_unknownId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/neighborhoods/00000000-0000-0000-0000-000000000000/join")
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest());
    }

    @Test
    void joinNeighborhood_unauthenticated_returns401() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Unauthenticated Join", "110001");

        mockMvc.perform(post("/api/v1/neighborhoods/" + neighborhoodId + "/join"))
                .andExpect(status().isUnauthorized());
    }

    // ── leave ────────────────────────────────────────────────────────────────

    @Test
    void leaveNeighborhood_success_returns204() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Dwarka", "110078");

        mockMvc.perform(post("/api/v1/neighborhoods/" + neighborhoodId + "/join")
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/neighborhoods/" + neighborhoodId + "/leave")
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNoContent());
    }

    @Test
    void leaveNeighborhood_notMember_returns400() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Rohini", "110085");

        mockMvc.perform(delete("/api/v1/neighborhoods/" + neighborhoodId + "/leave")
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest());
    }

    @Test
    void leaveNeighborhood_unauthenticated_returns401() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Unauthenticated Leave", "110001");

        mockMvc.perform(delete("/api/v1/neighborhoods/" + neighborhoodId + "/leave"))
                .andExpect(status().isUnauthorized());
    }

    // ── list members (public GET — no token required) ────────────────────────

    @Test
    void listMembers_returnsModerator() throws Exception {
        String neighborhoodId = createTestNeighborhood(tokenA, "Saket", "110017");

        mockMvc.perform(get("/api/v1/neighborhoods/" + neighborhoodId + "/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].role", is("MODERATOR")));
    }

    // ── my memberships ───────────────────────────────────────────────────────

    @Test
    void myMemberships_returnsSingleEntry() throws Exception {
        createTestNeighborhood(tokenA, "Saket", "110017");

        mockMvc.perform(get("/api/v1/users/me/memberships")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].role", is("MODERATOR")));
    }

    @Test
    void myMemberships_unauthenticated_returns401() throws Exception {
        // No Authorization header → security filter returns 401
        mockMvc.perform(get("/api/v1/users/me/memberships"))
                .andExpect(status().isUnauthorized());
    }

    // ── helper ───────────────────────────────────────────────────────────────

    private String createTestNeighborhood(String token, String name, String pincode) throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("name", name);
        body.put("pincode", pincode);

        String responseJson = mockMvc.perform(post("/api/v1/neighborhoods")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(responseJson).get("id").asText();
    }
}
