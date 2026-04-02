package com.reg.service.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reg.service.BaseIntegrationTest;
import com.reg.service.dtos.UserCreateDTO;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class UserControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OutboxRepository outboxRepository;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /users/register - Success")
    void register_ValidRequest_Returns201AndLocation() throws Exception {

        UserCreateDTO dto = new UserCreateDTO(
                "Олександр", "Коваленко", "Миколайович",
                "alex@example.com", "+380671112233"
        );

        // When & Then
        mockMvc.perform(post("/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(header().string("Location", containsString("/users/")))
                .andExpect(jsonPath("$.email").value(dto.email()))
                .andExpect(jsonPath("$.fullName").value(containsString("Коваленко Олександр")));
    }

    @Test
    @DisplayName("POST /users/register - Validation Failure")
    void register_InvalidEmail_Returns400() throws Exception {
        // Given - невалідний email
        UserCreateDTO invalidDto = new UserCreateDTO(
                "Іван", "Іванов", "Іванович",
                "not-an-email", "+380501234567"
        );

        // When & Then (обробляється ControllerAdvisor)
        mockMvc.perform(post("/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation Failed"))
                .andExpect(jsonPath("$.info.email").exists());
    }

    @Test
    @DisplayName("GET /users/{email} - Success")
    void getUserByEmail_ExistingUser_Returns200() throws Exception {
        // Given
        String email = "exists@test.com";
        registerTestUser(email);

        // When & Then
        mockMvc.perform(get("/users/{email}", email))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @DisplayName("GET /users/{email} - Not Found")
    void getUserByEmail_NonExisting_Returns404() throws Exception {
        // When & Then
        mockMvc.perform(get("/users/{email}", "missing@test.com"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(containsString("not found")));
    }

    @Test
    @DisplayName("GET /users/all - Pagination Works")
    void getAllUsers_ReturnsPagedResult() throws Exception {

        registerTestUser("user1@test.com");
        registerTestUser("user2@test.com");

        // When & Then
        mockMvc.perform(get("/users/all")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    private void registerTestUser(String email) throws Exception {
        UserCreateDTO dto = new UserCreateDTO("Тest", "Тest", "Тestenko", email, "+380" + (long)(Math.random() * 100000000L));
        mockMvc.perform(post("/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)));
    }
}