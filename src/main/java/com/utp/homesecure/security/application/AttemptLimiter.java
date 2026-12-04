package com.utp.homesecure.security.application;

import com.utp.homesecure.shared.application.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Freno simple en memoria contra la adivinación de contraseñas y el envío masivo de códigos. */
@Component
public class AttemptLimiter {
    private record Window(Instant start, int count) {}

    private static final Duration PERIOD = Duration.ofMinutes(15);
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public void check(String key, int max) {
        Instant now = Instant.now();
        if (windows.size() > 10_000) windows.values().removeIf(w -> w.start().plus(PERIOD).isBefore(now));
        Window window = windows.merge(key, new Window(now, 1), (old, fresh) ->
                old.start().plus(PERIOD).isBefore(now) ? fresh : new Window(old.start(), old.count() + 1));
        if (window.count() > max)
            throw new TooManyRequestsException("Demasiados intentos. Espera unos minutos y vuelve a probar");
    }

    public void clear(String key) {
        windows.remove(key);
    }
}
