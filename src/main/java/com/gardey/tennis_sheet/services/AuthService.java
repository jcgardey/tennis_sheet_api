package com.gardey.tennis_sheet.services;

import com.gardey.tennis_sheet.dtos.AuthResponseDTO;
import com.gardey.tennis_sheet.dtos.CurrentUserDTO;
import com.gardey.tennis_sheet.dtos.LoginRequestDTO;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.security.IssuedToken;
import com.gardey.tennis_sheet.security.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    /**
     * Checks email and password. Throws {@code BadCredentialsException} or {@code DisabledException},
     * which {@code GlobalExceptionHandler} maps to 401.
     */
    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        return issueTokenFor((User) authentication.getPrincipal());
    }

    // Extension point: a future loginWithGoogle(idToken) verifies the token with Google,
    // looks up the user by its verified email and ends here too.
    private AuthResponseDTO issueTokenFor(User user) {
        IssuedToken token = tokenService.issue(user);
        return new AuthResponseDTO(token.token(), AuthResponseDTO.BEARER, token.expiresIn(), mapToResponseDTO(user));
    }

    public CurrentUserDTO getCurrentUser(User user) {
        return mapToResponseDTO(user);
    }

    private CurrentUserDTO mapToResponseDTO(User user) {
        Person person = user.getPerson();
        return new CurrentUserDTO(user.getId(), person.getId(), person.getName(), person.getEmail(), user.getRoles());
    }
}
