package com.utp.homesecure.security.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.rememberme.TokenBasedRememberMeServices;

/** "Recordarme": solo crea la cookie persistente cuando el inicio de sesión lo pidió. */
public class OptionalRememberMeServices extends TokenBasedRememberMeServices {
    public static final String ATTRIBUTE = "homesecure.rememberMe";

    public OptionalRememberMeServices(String key, UserDetailsService details) {
        super(key, details);
        setTokenValiditySeconds(60 * 60 * 24 * 30);
    }

    @Override
    protected boolean rememberMeRequested(HttpServletRequest request, String parameter) {
        return Boolean.TRUE.equals(request.getAttribute(ATTRIBUTE));
    }
}
