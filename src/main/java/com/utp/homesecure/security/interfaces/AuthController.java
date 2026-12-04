package com.utp.homesecure.security.interfaces;

import com.utp.homesecure.home.application.HomeSetupService;
import com.utp.homesecure.security.application.AttemptLimiter;
import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.security.application.GoogleLoginService;
import com.utp.homesecure.security.application.PasswordRecoveryService;
import com.utp.homesecure.security.infrastructure.OptionalRememberMeServices;
import com.utp.homesecure.shared.application.UnauthorizedException;
import com.utp.homesecure.user.application.assemblers.UserDtoAssembler;
import com.utp.homesecure.user.application.commands.CreateUserCommand;
import com.utp.homesecure.user.application.dtos.UserDto;
import com.utp.homesecure.user.domain.aggregates.User;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public record LoginRequest(String email, String password, boolean remember) {}
    public record RegisterRequest(String firstName, String lastName, String email, String password,
                                  String phone, boolean sampleDevices) {}
    public record GoogleRequest(String credential) {}
    public record ForgotRequest(String email, String phone) {}
    public record VerifyRequest(String email, String code) {}
    public record ResetRequest(String email, String code, String password) {}

    private final AuthenticationManager manager;
    private final SecurityContextRepository contexts;
    private final OptionalRememberMeServices rememberMe;
    private final UserDetailsService details;
    private final UserRepository users;
    private final HomeSetupService setup;
    private final PasswordRecoveryService recovery;
    private final GoogleLoginService google;
    private final AttemptLimiter limiter;
    private final CurrentUser current;

    public AuthController(AuthenticationManager manager, SecurityContextRepository contexts,
                          OptionalRememberMeServices rememberMe, UserDetailsService details,
                          UserRepository users, HomeSetupService setup, PasswordRecoveryService recovery,
                          GoogleLoginService google, AttemptLimiter limiter, CurrentUser current) {
        this.manager = manager;
        this.contexts = contexts;
        this.rememberMe = rememberMe;
        this.details = details;
        this.users = users;
        this.setup = setup;
        this.recovery = recovery;
        this.google = google;
        this.limiter = limiter;
        this.current = current;
    }

    /** Además entrega la cookie CSRF a las páginas antes de iniciar sesión. */
    @GetMapping("/config")
    public Map<String, String> config() {
        return Map.of("googleClientId", google.clientId());
    }

    @GetMapping("/me")
    public UserDto me() {
        return UserDtoAssembler.toDto(current.require());
    }

    @PostMapping("/login")
    public UserDto login(@RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String email = body.email() == null ? "" : body.email().trim().toLowerCase(Locale.ROOT);
        if (!email.contains("@") || body.password() == null)
            throw new UnauthorizedException("Correo o contraseña incorrectos");
        String key = "login:" + email + ":" + request.getRemoteAddr();
        limiter.check(key, 10);
        Authentication auth;
        try {
            auth = manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, body.password()));
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Correo o contraseña incorrectos");
        }
        limiter.clear(key);
        return openSession(auth, body.remember(), request, response);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto register(@RequestBody RegisterRequest body, HttpServletRequest request,
                            HttpServletResponse response) {
        limiter.check("register:" + request.getRemoteAddr(), 20);
        User user = setup.createHome(new CreateUserCommand(body.firstName(), body.lastName(), body.email(),
                body.password(), null, body.phone()), body.sampleDevices());
        return openSession(authenticationFor(user), false, request, response);
    }

    @PostMapping("/google")
    public UserDto google(@RequestBody GoogleRequest body, HttpServletRequest request, HttpServletResponse response) {
        GoogleLoginService.Profile profile = google.verify(body.credential());
        User user = users.findByEmail(profile.email().toLowerCase(Locale.ROOT))
                .orElseGet(() -> setup.createHome(new CreateUserCommand(profile.firstName(), profile.lastName(),
                        profile.email(), UUID.randomUUID().toString(), null, null), true));
        if (!user.isActive()) throw new UnauthorizedException("Tu cuenta está desactivada");
        return openSession(authenticationFor(user), true, request, response);
    }

    @PostMapping("/forgot")
    public Map<String, String> forgot(@RequestBody ForgotRequest body, HttpServletRequest request) {
        limiter.check("forgot:" + request.getRemoteAddr(), 8);
        limiter.check("forgot:" + String.valueOf(body.email()).toLowerCase(Locale.ROOT), 4);
        recovery.requestCode(body.email(), body.phone());
        return Map.of("message", "Si los datos coinciden con una cuenta, recibirás un código en tu correo");
    }

    @PostMapping("/verify")
    public Map<String, Boolean> verify(@RequestBody VerifyRequest body, HttpServletRequest request) {
        limiter.check("verify:" + request.getRemoteAddr(), 20);
        recovery.verify(body.email(), body.code());
        return Map.of("valid", true);
    }

    @PostMapping("/reset")
    public Map<String, String> reset(@RequestBody ResetRequest body, HttpServletRequest request) {
        limiter.check("verify:" + request.getRemoteAddr(), 20);
        recovery.reset(body.email(), body.code(), body.password());
        return Map.of("message", "Contraseña actualizada");
    }

    private Authentication authenticationFor(User user) {
        UserDetails principal = details.loadUserByUsername(user.getAccountId().userAccountId());
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }

    private UserDto openSession(Authentication auth, boolean remember,
                                HttpServletRequest request, HttpServletResponse response) {
        if (request.getSession(false) != null) request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        request.setAttribute(OptionalRememberMeServices.ATTRIBUTE, remember);
        rememberMe.loginSuccess(request, response, auth);
        return UserDtoAssembler.toDto(current.require());
    }
}
