package com.gardey.tennis_sheet.services;

import com.gardey.tennis_sheet.dtos.AuthResponseDTO;
import com.gardey.tennis_sheet.dtos.CurrentUserDTO;
import com.gardey.tennis_sheet.dtos.LoginRequestDTO;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.Role;
import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.security.IssuedToken;
import com.gardey.tennis_sheet.security.TokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthService authService;

    private final User admin = new User(1L, "hash", true, true,
            new Person(10L, "Admin", "admin@example.com", "111"));

    @Test
    void login_WithValidCredentials_ShouldReturnTokenAndUser() {
        Authentication authenticated = UsernamePasswordAuthenticationToken.authenticated(
                admin, null, admin.getAuthorities());
        when(authenticationManager.authenticate(argThat(auth ->
                "admin@example.com".equals(auth.getPrincipal()) && "secret".equals(auth.getCredentials()))))
                .thenReturn(authenticated);
        when(tokenService.issue(admin)).thenReturn(new IssuedToken("jwt", 3600));

        AuthResponseDTO response = authService.login(new LoginRequestDTO("admin@example.com", "secret"));

        assertThat(response.accessToken()).isEqualTo("jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
        assertThat(response.user())
                .isEqualTo(new CurrentUserDTO(1L, 10L, "Admin", "admin@example.com", Set.of(Role.ADMIN)));
    }

    @Test
    void login_WithBadCredentials_ShouldThrowAndNotIssueToken() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(new LoginRequestDTO("admin@example.com", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokenService);
    }

    @Test
    void login_WhenUserDisabled_ShouldThrow() {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));

        assertThatThrownBy(() -> authService.login(new LoginRequestDTO("admin@example.com", "secret")))
                .isInstanceOf(DisabledException.class);
    }

    @Test
    void getCurrentUser_ShouldMapUserAndPerson() {
        assertThat(authService.getCurrentUser(admin))
                .isEqualTo(new CurrentUserDTO(1L, 10L, "Admin", "admin@example.com", Set.of(Role.ADMIN)));
    }
}
