package com.gardey.tennis_sheet.security;

import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.PlayerProfile;
import com.gardey.tennis_sheet.models.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci10ZW5uaXMtc2hlZXQtand0";
    private static final String OTHER_SECRET = "b3RoZXItc2VjcmV0LWtleS1mb3ItdGVubmlzLXNoZWV0LWp3dA==";

    private final TokenService tokenService = new TokenService(SECRET, 3600);

    private User user() {
        Person person = new Person(7L, "Jane Doe", "jane@example.com", "123");
        person.setPlayerProfile(new PlayerProfile(person));
        return new User(42L, "hash", true, true, person);
    }

    @Test
    void issue_ShouldReturnTokenThatParsesToUserId() {
        IssuedToken issued = tokenService.issue(user());

        assertThat(issued.expiresIn()).isEqualTo(3600);
        assertThat(tokenService.parse(issued.token())).contains(new TokenClaims(42L));
    }

    @Test
    void issue_ShouldIncludeEmailAndRolesClaims() {
        IssuedToken issued = tokenService.issue(user());

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .build()
                .parseSignedClaims(issued.token())
                .getPayload();
        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get(TokenService.EMAIL_CLAIM, String.class)).isEqualTo("jane@example.com");
        assertThat(claims.get(TokenService.ROLES_CLAIM, List.class)).containsExactly("ADMIN", "PLAYER");
    }

    @Test
    void parse_WhenTokenExpired_ShouldReturnEmpty() {
        TokenService expiredTokens = new TokenService(SECRET, -60);

        String token = expiredTokens.issue(user()).token();

        assertThat(tokenService.parse(token)).isEmpty();
    }

    @Test
    void parse_WhenSignedWithAnotherKey_ShouldReturnEmpty() {
        String token = new TokenService(OTHER_SECRET, 3600).issue(user()).token();

        assertThat(tokenService.parse(token)).isEmpty();
    }

    @Test
    void parse_WhenMalformed_ShouldReturnEmpty() {
        assertThat(tokenService.parse("not-a-jwt")).isEmpty();
        assertThat(tokenService.parse("")).isEmpty();
    }

    @Test
    void constructor_WhenSecretTooShort_ShouldFail() {
        assertThatThrownBy(() -> new TokenService("c2hvcnQ=", 3600))
                .isInstanceOf(WeakKeyException.class);
    }
}
