package com.fleet.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleet.user.entity.User;
import com.fleet.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/users/register - Should successfully register new user")
    void shouldRegisterUser() throws Exception {
        User user = new User(null, "alice", "Secret123", "USER", "Alice Smith", "alice@example.com");

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.role").value("USER"));

        assertThat(repository.findByUsername("alice")).isPresent();
    }

    @Test
    @DisplayName("POST /api/users/register - Should reject duplicate username")
    void shouldRejectDuplicateRegistration() throws Exception {
        User user = new User(null, "bob", "Secret123", "USER");

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Username already exists"));
    }

    @Test
    @DisplayName("POST /api/users/login - Should authenticate and return JWT token")
    void shouldLoginAndReturnJwt() throws Exception {
        User user = new User(null, "charlie", "Password123", "FLEET_MANAGER");
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk());

        User loginRequest = new User();
        loginRequest.setUsername("charlie");
        loginRequest.setPassword("Password123");

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("charlie"))
                .andExpect(jsonPath("$.role").value("FLEET_MANAGER"));
    }

    @Test
    @DisplayName("POST /api/users/login - Should fail with invalid credentials")
    void shouldFailLoginWithWrongPassword() throws Exception {
        User user = new User(null, "david", "CorrectPass", "USER");
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk());

        User loginRequest = new User();
        loginRequest.setUsername("david");
        loginRequest.setPassword("WrongPass");

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Full CRUD operations for User")
    void shouldPerformCompleteUserCrud() throws Exception {
        // 1. Create
        User user = new User(null, "eva", "Pass123", "USER", "Eva Green", "eva@fleet.com");
        String createRes = mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long userId = objectMapper.readTree(createRes).get("id").asLong();

        // 2. Read All
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("eva"))
                .andExpect(jsonPath("$[0].password").doesNotExist()); // Ensure password not leaked

        // 3. Read by ID
        mockMvc.perform(get("/api/users/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("eva"));

        // 4. Update
        User updateReq = new User();
        updateReq.setFullName("Eva Adams");
        updateReq.setRole("ADMIN");

        mockMvc.perform(put("/api/users/" + userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Eva Adams"))
                .andExpect(jsonPath("$.role").value("ADMIN"));

        // 5. Delete
        mockMvc.perform(delete("/api/users/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted successfully"));

        // Confirm deleted
        mockMvc.perform(get("/api/users/" + userId))
                .andExpect(status().isNotFound());
    }
}
