package com.gardey.tennis_sheet.controllers;

import com.gardey.tennis_sheet.dtos.AuthResponseDTO;
import com.gardey.tennis_sheet.dtos.CurrentUserDTO;
import com.gardey.tennis_sheet.dtos.LoginRequestDTO;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.Role;
import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.security.WithApiSecurity;
import com.gardey.tennis_sheet.services.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@WithApiSecurity
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    private final CurrentUserDTO currentUser =
            new CurrentUserDTO(1L, 10L, "Admin", "admin@example.com", Set.of(Role.ADMIN));

    @Test
    void login_WithValidCredentials_ShouldReturnToken() throws Exception {
        when(authService.login(any(LoginRequestDTO.class)))
                .thenReturn(new AuthResponseDTO("jwt", "Bearer", 3600, currentUser));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO("admin@example.com", "secret"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.email").value("admin@example.com"))
                .andExpect(jsonPath("$.user.roles[0]").value("ADMIN"));
    }

    @Test
    void login_WithBadCredentials_ShouldReturnUnauthorized() throws Exception {
        when(authService.login(any(LoginRequestDTO.class))).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO("admin@example.com", "wrong"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void me_WhenAuthenticated_ShouldReturnCurrentUser() throws Exception {
        User admin = new User(1L, "hash", true, true, new Person(10L, "Admin", "admin@example.com", "111"));
        when(authService.getCurrentUser(admin)).thenReturn(currentUser);

        mockMvc.perform(get("/api/auth/me").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.personId").value(10))
                .andExpect(jsonPath("$.name").value("Admin"))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"));
    }

    @Test
    void me_WithoutToken_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }
}
