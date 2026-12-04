package com.utp.homesecure.user.application.handlers.commands;

import com.utp.homesecure.shared.application.ForbiddenException;
import com.utp.homesecure.user.application.assemblers.UserDtoAssembler;
import com.utp.homesecure.user.application.commands.CreateUserCommand;
import com.utp.homesecure.user.application.commands.SetUserActiveCommand;
import com.utp.homesecure.user.application.commands.UpdateUserCommand;
import com.utp.homesecure.user.application.dtos.UserDto;
import com.utp.homesecure.user.application.failure.UserFailure;
import com.utp.homesecure.user.application.failure.UserFailureException;
import com.utp.homesecure.user.domain.aggregates.User;
import com.utp.homesecure.user.domain.enums.Role;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import com.utp.homesecure.user.domain.valueobjects.Email;
import com.utp.homesecure.user.domain.valueobjects.PasswordHash;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@Transactional
public class UserCommandHandler {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserCommandHandler(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    // Registra una cuenta nueva que crea su propio hogar y queda como administrador
    public User registerHome(CreateUserCommand command) {
        return users.save(build(command, Role.ADMINISTRATOR));
    }

    // Agrega un integrante al hogar del administrador
    public UserDto addMember(String homeAccountId, CreateUserCommand command) {
        User user = build(command, command.role() == null ? Role.OWNER : command.role());
        user.assignHome(homeAccountId);
        return UserDtoAssembler.toDto(users.save(user));
    }

    public UserDto update(String homeAccountId, UpdateUserCommand command) {
        User user = find(homeAccountId, command.userId());
        Email email = email(command.email());
        if (!email.equals(user.getEmail()) && users.existsByEmail(email.value()))
            throw new UserFailureException(new UserFailure.DuplicateEmail());
        requireName(command.firstName(), command.lastName());
        user.updateProfile(command.firstName(), command.lastName(), email);
        user.changePhone(command.phone());
        if (command.role() != null && command.role() != user.getRole()) {
            if (user.isHomeFounder())
                throw new ForbiddenException("No se puede cambiar el rol de quien creó el hogar");
            user.changeRole(command.role());
        }
        if (command.password() != null && !command.password().isBlank())
            user.changePasswordHash(hash(command.password()));
        return UserDtoAssembler.toDto(users.update(user));
    }

    // cambia el estado del usuario
    public UserDto setActive(String homeAccountId, SetUserActiveCommand command) {
        User user = find(homeAccountId, command.userId());
        if (user.isHomeFounder() && !command.active())
            throw new ForbiddenException("No se puede desactivar a quien creó el hogar");
        if (command.active() != user.isActive()) {
            if (command.active()) user.activate(); else user.deactivate();
        }
        return UserDtoAssembler.toDto(users.update(user));
    }

    public UserDto setCameras(String homeAccountId, Long userId, Set<Long> cameraIds) {
        User user = find(homeAccountId, userId);
        if (user.getRole() != Role.GUEST)
            throw new IllegalStateException("Solo los invitados necesitan permisos por cámara");
        Set.copyOf(user.getAuthorizedCameraIds()).forEach(user::revokeCameraAccess);
        if (cameraIds != null) cameraIds.forEach(user::grantCameraAccess);
        return UserDtoAssembler.toDto(users.update(user));
    }

    public void delete(String homeAccountId, Long userId) {
        User user = find(homeAccountId, userId);
        if (user.isHomeFounder())
            throw new ForbiddenException("No se puede eliminar a quien creó el hogar");
        users.deleteById(userId);
    }

    public void resetPassword(User user, String newPassword) {
        user.changePasswordHash(hash(newPassword));
        users.update(user);
    }

    private User build(CreateUserCommand command, Role role) {
        Email email = email(command.email());
        if (users.existsByEmail(email.value()))
            throw new UserFailureException(new UserFailure.DuplicateEmail());
        requireName(command.firstName(), command.lastName());
        User user = new User(command.firstName(), command.lastName(), email, hash(command.password()), role);
        user.changePhone(command.phone());
        return user;
    }

    private User find(String homeAccountId, Long id) {
        return users.findById(id)
                .filter(u -> u.getHomeAccountId().equals(homeAccountId))
                .orElseThrow(() -> new UserFailureException(new UserFailure.UserNotFound()));
    }

    private PasswordHash hash(String password) {
        if (password == null || password.length() < 8 || password.length() > 72)
            throw invalid("La contraseña debe tener entre 8 y 72 caracteres");
        return new PasswordHash(encoder.encode(password));
    }

    private static Email email(String value) {
        try {
            return new Email(value);
        } catch (IllegalArgumentException ex) {
            throw invalid("El correo electrónico no es válido");
        }
    }

    private static void requireName(String first, String last) {
        if (first == null || first.isBlank() || last == null || last.isBlank())
            throw invalid("El nombre y el apellido son obligatorios");
    }

    private static UserFailureException invalid(String detail) {
        return new UserFailureException(new UserFailure.InvalidUserData(detail));
    }
}
