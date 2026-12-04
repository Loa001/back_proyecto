package com.utp.homesecure.security.application;

import com.utp.homesecure.notification.MailSender;
import com.utp.homesecure.security.infrastructure.PasswordResetEntity;
import com.utp.homesecure.security.infrastructure.PasswordResetRepository;
import com.utp.homesecure.user.application.handlers.commands.UserCommandHandler;
import com.utp.homesecure.user.domain.aggregates.User;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class PasswordRecoveryService {
    private static final String INVALID = "El código no es válido o ya expiró";

    private final UserRepository users;
    private final PasswordResetRepository resets;
    private final PasswordEncoder encoder;
    private final MailSender mail;
    private final UserCommandHandler commands;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecoveryService(UserRepository users, PasswordResetRepository resets,
                                   PasswordEncoder encoder, MailSender mail, UserCommandHandler commands) {
        this.users = users;
        this.resets = resets;
        this.encoder = encoder;
        this.mail = mail;
        this.commands = commands;
    }

    /** Nunca revela si los datos coinciden con una cuenta. */
    @Transactional
    public void requestCode(String email, String phone) {
        Optional<User> found = users.findByEmail(normalize(email))
                .filter(User::isActive)
                .filter(u -> u.getPhone() == null || digits(u.getPhone()).equals(digits(phone)));
        if (found.isEmpty()) return;
        User user = found.get();
        String code = String.format("%06d", random.nextInt(1_000_000));
        PasswordResetEntity reset = new PasswordResetEntity();
        reset.setAccountId(user.getAccountId().userAccountId());
        reset.setCodeHash(encoder.encode(code));
        reset.setExpiresAt(Instant.now().plus(Duration.ofMinutes(15)));
        resets.save(reset);
        mail.sendRecoveryCode(user.getEmail().value(), code);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void verify(String email, String code) {
        check(email, code);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void reset(String email, String code, String newPassword) {
        User user = check(email, code);
        // Se valida antes de llamar al manejador para que un error aquí no deshaga la transacción.
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 72)
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 72 caracteres");
        commands.resetPassword(user, newPassword);
        resets.deleteById(user.getAccountId().userAccountId());
    }

    private User check(String email, String code) {
        User user = users.findByEmail(normalize(email))
                .orElseThrow(() -> new IllegalArgumentException(INVALID));
        PasswordResetEntity reset = resets.findById(user.getAccountId().userAccountId())
                .orElseThrow(() -> new IllegalArgumentException(INVALID));
        if (reset.getExpiresAt().isBefore(Instant.now()) || reset.getAttempts() >= 5)
            throw new IllegalArgumentException(INVALID);
        if (code == null || !encoder.matches(code.trim(), reset.getCodeHash())) {
            reset.setAttempts(reset.getAttempts() + 1);
            resets.save(reset);
            throw new IllegalArgumentException(INVALID);
        }
        return user;
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String digits(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }
}
