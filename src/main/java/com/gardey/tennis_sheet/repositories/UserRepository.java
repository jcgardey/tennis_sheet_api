package com.gardey.tennis_sheet.repositories;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.gardey.tennis_sheet.models.User;

import java.util.Optional;

@Repository 
public interface UserRepository extends JpaRepository<User, Long>  {

    @EntityGraph(attributePaths = {"person", "person.playerProfile", "person.coachProfile"})
    Optional<User> findByPersonEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"person", "person.playerProfile", "person.coachProfile"})
    Optional<User> findWithPersonById(Long id);
    
}
