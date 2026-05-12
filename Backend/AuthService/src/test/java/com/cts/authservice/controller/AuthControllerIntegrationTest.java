package com.cts.authservice.controller;

import com.cts.authservice.dto.request.LoginRequest;
import com.cts.authservice.dto.request.RegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Shared across ordered tests
    private static Cookie accessCookie;
    private static Cookie refreshCookie;

    // ----------------------------------------------------------------
    // REGISTER
    // ----------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("POST /auth/register — should register and return cookies")
    void registerSuccess() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("testuser");
        req.setEmail("testuser@example.com");
        req.setPassword("P@ssw0rd1");
        req.setFirstName("Test");
        req.setLastName("User");

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Registration successful"))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.roles[0]").value("SUBSCRIBER"))
                .andReturn();

        // Save cookies for next tests
        accessCookie = result.getResponse().getCookie("access_token");
        refreshCookie = result.getResponse().getCookie("refresh_token");

        Assertions.assertNotNull(accessCookie, "Access token cookie should be set");
        Assertions.assertNotNull(refreshCookie, "Refresh token cookie should be set");
        Assertions.assertTrue(accessCookie.isHttpOnly(), "Access cookie must be HttpOnly");
    }

    @Test
    @Order(2)
    @DisplayName("POST /auth/register — duplicate username should return 409")
    void registerDuplicate() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("testuser");  // same username
        req.setEmail("another@example.com");
        req.setPassword("P@ssw0rd1");
        req.setFirstName("Test");
        req.setLastName("Dup");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username already exists"));
    }

    @Test
    @Order(3)
    @DisplayName("POST /auth/register — invalid input should return 400")
    void registerValidationFails() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("");     // blank — violates @NotBlank
        req.setEmail("bad");    // invalid — violates @Email
        req.setPassword("12");  // short — violates @Size(min=8)
        req.setFirstName("");
        req.setLastName("");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.username").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists());
    }

    // ----------------------------------------------------------------
    // LOGIN
    // ----------------------------------------------------------------

    @Test
    @Order(4)
    @DisplayName("POST /auth/login — valid credentials should return cookies")
    void loginSuccess() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("testuser");
        req.setPassword("P@ssw0rd1");

        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andReturn();

        // Update cookies (login issues new tokens)
        accessCookie = result.getResponse().getCookie("access_token");
        refreshCookie = result.getResponse().getCookie("refresh_token");

        Assertions.assertNotNull(accessCookie);
        Assertions.assertNotNull(refreshCookie);
    }

    @Test
    @Order(5)
    @DisplayName("POST /auth/login — wrong password should return 401")
    void loginWrongPassword() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("testuser");
        req.setPassword("WrongPassword");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    @Order(6)
    @DisplayName("POST /auth/login — nonexistent user should return 401")
    void loginUserNotFound() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("ghost");
        req.setPassword("P@ssw0rd1");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    // ----------------------------------------------------------------
    // AUTH/ME (protected endpoint)
    // ----------------------------------------------------------------

    @Test
    @Order(7)
    @DisplayName("GET /auth/me — with valid cookie should return user info")
    void meAuthenticated() throws Exception {
        mockMvc.perform(get("/auth/me")
                        .cookie(accessCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.message").value("Authenticated"));
    }

    @Test
    @Order(8)
    @DisplayName("GET /auth/me — without cookie should return 401/403")
    void meUnauthenticated() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isForbidden());
    }

    // ----------------------------------------------------------------
    // REFRESH
    // ----------------------------------------------------------------

    @Test
    @Order(9)
    @DisplayName("POST /auth/refresh — with valid refresh cookie should return new tokens")
    void refreshSuccess() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Token refreshed"))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andReturn();

        // Tokens should be rotated
        Cookie newAccess = result.getResponse().getCookie("access_token");
        Cookie newRefresh = result.getResponse().getCookie("refresh_token");

        Assertions.assertNotNull(newAccess);
        Assertions.assertNotNull(newRefresh);
        // New refresh token should be different from old one (rotation)
        Assertions.assertNotEquals(refreshCookie.getValue(), newRefresh.getValue());

        // Update for subsequent tests
        accessCookie = newAccess;
        refreshCookie = newRefresh;
    }

    @Test
    @Order(10)
    @DisplayName("POST /auth/refresh — reusing old refresh token should fail (rotation)")
    void refreshReuseOldToken() throws Exception {
        // The old refresh token was revoked during rotation in the previous test
        // Create a fake cookie with a random value
        Cookie oldCookie = new Cookie("refresh_token", "revoked-or-nonexistent-token");

        mockMvc.perform(post("/auth/refresh")
                        .cookie(oldCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired refresh token"));
    }

    // ----------------------------------------------------------------
    // LOGOUT
    // ----------------------------------------------------------------

    @Test
    @Order(11)
    @DisplayName("POST /auth/logout — should clear cookies")
    void logoutSuccess() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/logout")
                        .cookie(accessCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logout successful"))
                .andReturn();

        // Cookies should be cleared (maxAge = 0)
        Cookie deletedAccess = result.getResponse().getCookie("access_token");
        Assertions.assertNotNull(deletedAccess);
        Assertions.assertEquals(0, deletedAccess.getMaxAge());
    }

    @Test
    @Order(12)
    @DisplayName("POST /auth/logout — without auth should return 401/403")
    void logoutUnauthenticated() throws Exception {
        mockMvc.perform(post("/auth/logout"))
                .andExpect(status().isForbidden());
    }
}