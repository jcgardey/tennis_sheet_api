package com.gardey.tennis_sheet.repositories;

import com.gardey.tennis_sheet.models.CoachProfile;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.PlayerProfile;
import com.gardey.tennis_sheet.models.Role;
import com.gardey.tennis_sheet.models.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private EntityManager entityManager;

    private Person person;
    private User user;

    @BeforeEach
    void setUp() {
        person = new Person("Jane Doe", "Jane@Example.com", "123");
        person.setPlayerProfile(new PlayerProfile(person));
        person.setCoachProfile(new CoachProfile(person));
        personRepository.save(person);
        user = userRepository.save(new User("hash", false, true, person));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findWithPersonById_ShouldLoadPersonAndProfiles() {
        User found = userRepository.findWithPersonById(user.getId()).orElseThrow();
        entityManager.clear(); // detach: lazy associations would fail from here on

        assertThat(found.getPerson().getName()).isEqualTo("Jane Doe");
        assertThat(found.getRoles()).containsExactly(Role.COACH, Role.PLAYER);
    }

    @Test
    void findByPersonEmailIgnoreCase_ShouldIgnoreCase() {
        assertThat(userRepository.findByPersonEmailIgnoreCase("jane@example.com"))
                .map(User::getId)
                .contains(user.getId());
        assertThat(userRepository.findByPersonEmailIgnoreCase("nobody@example.com")).isEmpty();
    }

    @Test
    void save_WhenPersonAlreadyHasAccount_ShouldFail() {
        Person samePerson = personRepository.findById(person.getId()).orElseThrow();

        assertThatThrownBy(() -> userRepository.saveAndFlush(new User("other", false, true, samePerson)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_WhenEmailAlreadyUsed_ShouldFail() {
        assertThatThrownBy(() -> personRepository.saveAndFlush(new Person("Other", "Jane@Example.com", "456")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
