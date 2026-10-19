package com.gardey.tennis_sheet.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.ArrayList;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    /* 
     * @Autowired
     * private UsuarioRepository usuarioRepository;
     */

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if ("admin".equals(username)) {
            // test1234
            String passwordHash = "$2a$10$lnphCOtVKpAjDIxzfCdzGO9acggCSis2yN0jPmJbNqjpPfVzEts9S";
            
            return new User("admin", passwordHash, new ArrayList<>());
        } else {
            throw new UsernameNotFoundException("Usuario no encontrado: " + username);
        }
    }
}
