package com.gardey.tennis_sheet.security;

import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.repositories.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Authenticates requests that carry a valid {@code Authorization: Bearer} token.
 * Invalid or expired tokens, and missing or disabled users, leave the request
 * unauthenticated, so Spring Security answers 401 instead of the filter failing.
 *
 * Not a {@code @Component}: {@code SecurityConfig} builds it, so it only runs inside
 * the security filter chain and isn't registered a second time as a servlet filter.
 */
public class JwtRequestFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final UserRepository userRepository;
    private final TokenService tokenService;

    public JwtRequestFilter(UserRepository userRepository, TokenService tokenService) {
        this.userRepository = userRepository;
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            resolveUser(request).ifPresent(user -> {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        user, null, user.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            });
        }
        chain.doFilter(request, response);
    }

    private Optional<User> resolveUser(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        return tokenService.parse(header.substring(BEARER_PREFIX.length()))
                .map(TokenClaims::userId)
                .flatMap(userRepository::findWithPersonById)
                .filter(User::isEnabled);
    }
}
