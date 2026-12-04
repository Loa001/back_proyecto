package com.utp.homesecure.shared.infrastructure.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Convierte la cadena de conexión de Neon (postgresql://usuario:clave@host/bd) al formato JDBC. */
public final class DatabaseUrl {
    private DatabaseUrl() {}

    public record Jdbc(String url, String user, String password) {}

    public static Jdbc parse(String raw) {
        URI uri = URI.create(raw.trim());
        if (uri.getHost() == null || uri.getUserInfo() == null)
            throw new IllegalArgumentException("DATABASE_URL debe tener la forma postgresql://usuario:clave@host/base");
        String[] credentials = uri.getRawUserInfo().split(":", 2);
        String port = uri.getPort() > 0 ? ":" + uri.getPort() : "";
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery().replace("channel_binding=", "channelBinding=");
        return new Jdbc("jdbc:postgresql://" + uri.getHost() + port + uri.getRawPath() + query,
                decode(credentials[0]), credentials.length > 1 ? decode(credentials[1]) : "");
    }

    public static void apply(String raw) {
        if (raw == null || raw.isBlank()) return;
        Jdbc jdbc = parse(raw);
        System.setProperty("spring.datasource.url", jdbc.url());
        System.setProperty("spring.datasource.username", jdbc.user());
        System.setProperty("spring.datasource.password", jdbc.password());
    }

    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
