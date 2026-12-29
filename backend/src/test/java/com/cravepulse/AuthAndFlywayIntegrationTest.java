package com.cravepulse;

import com.cravepulse.auth.AuthDtos;
import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.auth.UserRole;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndFlywayIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void flywaySeedsUsersAndRejectsAdminPublicRegistration() throws Exception {
        assertThat(userRepository.count()).isGreaterThanOrEqualTo(4);

        AuthDtos.RegisterRequest adminReq = new AuthDtos.RegisterRequest();
        adminReq.setName("Fake Admin");
        adminReq.setEmail("fakeadmin@test.com");
        adminReq.setPhone("9999999999");
        adminReq.setPassword("Password123");
        adminReq.setRole(UserRole.ADMIN);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void registerLoginAndBlockedUserTokenRejection() throws Exception {
        AuthDtos.RegisterRequest req = new AuthDtos.RegisterRequest();
        req.setName("Test Buyer");
        req.setEmail("buyer1@test.com");
        req.setPhone("9876500001");
        req.setPassword("BuyerPass1");
        req.setRole(UserRole.CUSTOMER);

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("buyer1@test.com"));

        // Block user
        User user = userRepository.findByEmailIgnoreCase("buyer1@test.com").orElseThrow();
        user.setActive(false);
        userRepository.save(user);

        // Previously issued token must now be rejected
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        // Login must be rejected with 403
        AuthDtos.LoginRequest loginReq = new AuthDtos.LoginRequest();
        loginReq.setEmail("buyer1@test.com");
        loginReq.setPassword("BuyerPass1");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isForbidden());
    }
}
