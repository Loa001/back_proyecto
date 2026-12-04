package com.utp.homesecure.security.application;

import com.utp.homesecure.shared.application.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

/** Verifica el token de "Continuar con Google". Se activa al definir GOOGLE_CLIENT_ID. */
@Service
public class GoogleLoginService {
    public record Profile(String email, String firstName, String lastName) {}

    private final String clientId;
    private volatile JwtDecoder decoder;

    public GoogleLoginService(@Value("${homesecure.google-client-id}") String clientId) {
        this.clientId = clientId.trim();
    }

    public String clientId() {
        return clientId;
    }

    public Profile verify(String credential) {
        if (clientId.isEmpty()) throw new IllegalStateException("El acceso con Google no está configurado");
        if (decoder == null)
            decoder = NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
        Jwt token;
        try {
            token = decoder.decode(credential);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("No se pudo validar la cuenta de Google");
        }
        String issuer = token.getClaimAsString("iss");
        String email = token.getClaimAsString("email");
        if (token.getAudience() == null || !token.getAudience().contains(clientId)
                || !("https://accounts.google.com".equals(issuer) || "accounts.google.com".equals(issuer))
                || !Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))
                || email == null || !email.contains("@"))
            throw new UnauthorizedException("No se pudo validar la cuenta de Google");
        return new Profile(email,
                orDefault(token.getClaimAsString("given_name"), email.substring(0, email.indexOf('@'))),
                orDefault(token.getClaimAsString("family_name"), "Google"));
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
