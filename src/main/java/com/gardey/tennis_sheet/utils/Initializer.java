package com.gardey.tennis_sheet.utils;
import com.gardey.tennis_sheet.models.Person;
import com.gardey.tennis_sheet.models.User;
import com.gardey.tennis_sheet.repositories.PersonRepository;
import com.gardey.tennis_sheet.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class Initializer {

    private final String adminEmail;
    private final String adminPassword;

    public Initializer(@Value("${app.admin.email}") String adminEmail,
            @Value("${app.admin.password}") String adminPassword) {
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Bean
    public CommandLineRunner initAdminUser(UserRepository userRepository, PersonRepository personRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.findByPersonEmailIgnoreCase(adminEmail).isEmpty()) {
                Person adminPerson = personRepository.findByEmailIgnoreCase(adminEmail)
                        .orElseGet(() -> personRepository.save(new Person("Admin", adminEmail, "1111")));
                User admin = new User(passwordEncoder.encode(adminPassword), true,true, adminPerson);
                userRepository.save(admin);
                System.out.println(">> Admin user created with email: " + adminEmail);
            }
        };
    }
}