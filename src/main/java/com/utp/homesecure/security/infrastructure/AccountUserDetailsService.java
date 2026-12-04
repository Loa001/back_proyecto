package com.utp.homesecure.security.infrastructure;

import com.utp.homesecure.user.domain.aggregates.User;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Se puede buscar por correo (inicio de sesión) o por accountId (cookie "recordarme"). */
@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public AccountUserDetailsService(UserRepository users) { this.users = users; }

    @Override
    public UserDetails loadUserByUsername(String username) {
        User user = (username.contains("@") ? users.findByEmail(username) : users.findByAccountId(username))
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getAccountId().userAccountId())
                .password(user.getPasswordHash().value())
                .disabled(!user.isActive())
                .roles(user.getRole().name())
                .build();
    }
}
