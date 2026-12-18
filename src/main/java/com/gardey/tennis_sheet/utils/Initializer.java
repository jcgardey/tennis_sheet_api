package com.gardey.tennis_sheet.utils;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.repositories.PersonRepository;
import com.gardey.tennis_sheet.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@Configuration
public class Initializer {

    private static final Logger log = LoggerFactory.getLogger(Initializer.class);

    private final String adminEmail;
    private final String adminPassword;

    public Initializer(@Value("${app.admin.email}") String adminEmail,
            @Value("${app.admin.password}") String adminPassword) {
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    /**
     * Seeds the admin account if it doesn't exist. There is no default password on purpose:
     * without ADMIN_PASSWORD nothing is seeded, so no deployment gets a well-known admin login.
     */
    @Bean
    public CommandLineRunner initAdminUser(UserRepository userRepository, PersonRepository personRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            Optional<User> existing = userRepository.findByPersonEmailIgnoreCase(adminEmail);
            if (existing.isPresent()) {
                if (!existing.get().isAdmin()) {
                    log.warn("ADMIN_EMAIL {} belongs to an account that isn't an admin, so no admin was seeded", adminEmail);
                }
                return;
            }
            if (adminPassword == null || adminPassword.isBlank()) {
                log.warn("No admin account for {} and ADMIN_PASSWORD is not set, so no admin was seeded", adminEmail);
                return;
            }
            Person adminPerson = personRepository.findByEmailIgnoreCase(adminEmail)
                    .orElseGet(() -> personRepository.save(new Person("Admin", adminEmail, "1111")));
            userRepository.save(new User(passwordEncoder.encode(adminPassword), true, true, adminPerson));
            log.info("Admin user created with email: {}", adminEmail);
        };
    }
}
