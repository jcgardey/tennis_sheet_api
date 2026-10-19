package com.gardey.tennis_sheet.repositories;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.gardey.tennis_sheet.models.User;

@Repository 
public interface UserRepository extends JpaRepository<User, Long>  {

    public User findByPersonEmailIgnoreCase(String email);
    
}
