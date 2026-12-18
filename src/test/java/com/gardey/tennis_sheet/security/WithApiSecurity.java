package com.gardey.tennis_sheet.security;

import com.gardey.tennis_sheet.config.SecurityConfig;
import com.gardey.tennis_sheet.repositories.UserRepository;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Loads the real {@link SecurityConfig} in a {@code @WebMvcTest}, mocking the beans it needs
 * that the slice doesn't include. Combine it with {@code @WithMockUser(roles = "ADMIN")}
 * to call admin-only endpoints.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import(SecurityConfig.class)
@MockitoBean(types = {TokenService.class, UserRepository.class, UserDetailsService.class})
public @interface WithApiSecurity {
}
