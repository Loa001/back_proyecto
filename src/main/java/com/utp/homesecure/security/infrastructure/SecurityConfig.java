package com.utp.homesecure.security.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.UUID;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService details, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(details);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    OptionalRememberMeServices rememberMeServices(UserDetailsService details,
                                                  @Value("${homesecure.remember-me-key}") String key) {
        // Sin clave fija las sesiones recordadas se invalidan al reiniciar el servidor.
        return new OptionalRememberMeServices(key.isBlank() ? UUID.randomUUID().toString() : key, details);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, SecurityContextRepository repository,
                                    OptionalRememberMeServices rememberMe) throws Exception {
        http
                .securityContext(c -> c.securityContextRepository(repository))
                .csrf(c -> c.spa().ignoringRequestMatchers("/api/v1/hardware/**"))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/v1/auth/**", "/api/v1/hardware/**", "/api/v1/health").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .rememberMe(r -> r.rememberMeServices(rememberMe).key(rememberMe.getKey()))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(l -> l.logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable());
        return http.build();
    }
}
