package com.gardey.tennis_sheet.security;

import com.gardey.tennis_sheet.controllers.CourtController;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.PlayerProfile;
import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.repositories.UserRepository;
import com.gardey.tennis_sheet.services.CourtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourtController.class)
@WithApiSecurity
class SecurityRulesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private CourtService courtService;

    @Test
    void request_WithoutToken_ShouldReturnUnauthorizedJson() throws Exception {
        mockMvc.perform(get("/api/courts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    @WithMockUser(roles = "PLAYER")
    void read_AsPlayer_ShouldReturnForbiddenJson() throws Exception {
        mockMvc.perform(get("/api/courts"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    @WithMockUser(roles = {"COACH", "PLAYER"})
    void write_AsCoach_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(post("/api/courts").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"C\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void read_AsAdmin_ShouldReturnOk() throws Exception {
        when(courtService.getAllCourts()).thenReturn(List.of());

        mockMvc.perform(get("/api/courts")).andExpect(status().isOk());
    }

    @Test
    void request_WithValidTokenOfAdmin_ShouldReturnOk() throws Exception {
        when(tokenService.parse("valid")).thenReturn(Optional.of(new TokenClaims(1L)));
        when(userRepository.findWithPersonById(1L)).thenReturn(Optional.of(user(true, true)));
        when(courtService.getAllCourts()).thenReturn(List.of());

        mockMvc.perform(get("/api/courts").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk());
    }

    @Test
    void request_WithValidTokenOfPlayer_ShouldReturnForbidden() throws Exception {
        when(tokenService.parse("valid")).thenReturn(Optional.of(new TokenClaims(2L)));
        when(userRepository.findWithPersonById(2L)).thenReturn(Optional.of(user(false, true)));

        mockMvc.perform(get("/api/courts").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isForbidden());
    }

    @Test
    void request_WithInvalidToken_ShouldReturnUnauthorized() throws Exception {
        when(tokenService.parse("invalid")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/courts").header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void request_WithTokenOfDisabledUser_ShouldReturnUnauthorized() throws Exception {
        when(tokenService.parse("valid")).thenReturn(Optional.of(new TokenClaims(1L)));
        when(userRepository.findWithPersonById(1L)).thenReturn(Optional.of(user(true, false)));

        mockMvc.perform(get("/api/courts").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void request_WithTokenOfDeletedUser_ShouldReturnUnauthorized() throws Exception {
        when(tokenService.parse("valid")).thenReturn(Optional.of(new TokenClaims(99L)));
        when(userRepository.findWithPersonById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/courts").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isUnauthorized());
    }

    private User user(boolean admin, boolean enabled) {
        Person person = new Person(10L, "Jane", "jane@example.com", "123");
        person.setPlayerProfile(new PlayerProfile(person));
        return new User(1L, "hash", admin, enabled, person);
    }
}
