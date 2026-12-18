package com.gardey.tennis_sheet.models;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    private Person person() {
        return new Person(1L, "Jane Doe", "jane@example.com", "123");
    }

    @Test
    void getRoles_WhenAdminWithoutProfiles_ShouldReturnOnlyAdmin() {
        User user = new User("hash", true, true, person());

        assertThat(user.getRoles()).containsExactly(Role.ADMIN);
    }

    @Test
    void getRoles_WhenPlayer_ShouldReturnPlayer() {
        Person person = person();
        person.setPlayerProfile(new PlayerProfile(person));

        User user = new User("hash", false, true, person);

        assertThat(user.getRoles()).containsExactly(Role.PLAYER);
    }

    @Test
    void getRoles_WhenPlayerAndCoach_ShouldReturnBoth() {
        Person person = person();
        person.setPlayerProfile(new PlayerProfile(person));
        person.setCoachProfile(new CoachProfile(person));

        User user = new User("hash", false, true, person);

        assertThat(user.getRoles()).containsExactly(Role.COACH, Role.PLAYER);
    }

    @Test
    void getAuthorities_ShouldPrefixRolesWithRole() {
        Person person = person();
        person.setPlayerProfile(new PlayerProfile(person));

        User user = new User("hash", true, true, person);

        assertThat(user.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN", "ROLE_PLAYER");
    }

    @Test
    void getUsername_ShouldReturnPersonEmail() {
        assertThat(new User("hash", true, true, person()).getUsername()).isEqualTo("jane@example.com");
    }
}
