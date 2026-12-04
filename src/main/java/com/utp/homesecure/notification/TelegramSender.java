package com.utp.homesecure.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class TelegramSender {
    private static final Logger log = LoggerFactory.getLogger(TelegramSender.class);

    private final String token;

    public TelegramSender(@Value("${homesecure.telegram.bot-token}") String token) {
        this.token = token.trim();
    }

    public boolean isConfigured() {
        return !token.isEmpty();
    }

    @Async
    public void send(String chatId, String text) {
        if (!isConfigured()) return;
        try {
            RestClient.create().post().uri("https://api.telegram.org/bot{token}/sendMessage", token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException ex) {
            // El mensaje de la excepción incluiría la URL con el token, por eso no se registra.
            log.error("No se pudo enviar el mensaje de Telegram");
        }
    }
}
