package com.gardey.tennis_sheet.security;

import com.gardey.tennis_sheet.models.Role;
import com.gardey.tennis_sheet.models.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Issues and parses the API's own access tokens. It doesn't check credentials, so any
 * login method (password today, Google later) ends up calling {@link #issue(User)}.
 */
@Component
public class TokenService {

    static final String EMAIL_CLAIM = "email";
    static final String ROLES_CLAIM = "roles";

    private final SecretKey key;
    private final Duration expiration;

    public TokenService(@Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration}") long expirationSeconds) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expiration = Duration.ofSeconds(expirationSeconds);
    }

    public IssuedToken issue(User user) {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim(EMAIL_CLAIM, user.getUsername())
                .claim(ROLES_CLAIM, user.getRoles().stream().map(Role::name).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(key)
                .compact();
        return new IssuedToken(token, expiration.toSeconds());
    }

    /** Returns the token's claims, or empty if it's malformed, expired or signed with another key. */
    public Optional<TokenClaims> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(new TokenClaims(Long.valueOf(claims.getSubject())));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
