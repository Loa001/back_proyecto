package com.utp.homesecure.security.application;

import com.utp.homesecure.shared.application.ForbiddenException;
import com.utp.homesecure.shared.application.UnauthorizedException;
import com.utp.homesecure.user.domain.aggregates.User;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Usuario de la petición actual, releído de la base de datos para respetar bajas y cambios de rol. */
@Component
public class CurrentUser {
    private final UserRepository users;

    public CurrentUser(UserRepository users) { this.users = users; }

    public User require() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken)
            throw new UnauthorizedException("Inicia sesión para continuar");
        return users.findByAccountId(auth.getName())
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("Tu cuenta ya no está disponible"));
    }

    /** Administradores y miembros. */
    public User requireController() {
        User user = require();
        if (!user.canControlAlarm()) throw new ForbiddenException("Tu rol de invitado no permite esta acción");
        return user;
    }

    public User requireDeviceManager() {
        User user = require();
        if (!user.canManageDevices()) throw new ForbiddenException("Solo un administrador puede gestionar dispositivos");
        return user;
    }

    public User requireUserManager() {
        User user = require();
        if (!user.canManageUsers()) throw new ForbiddenException("Solo un administrador puede gestionar usuarios");
        return user;
    }
}
