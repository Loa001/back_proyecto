package com.utp.homesecure.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Envía correo mediante la API HTTP de Brevo (Render gratuito bloquea los puertos SMTP).
 * Sin BREVO_API_KEY y MAIL_FROM el contenido solo se escribe en el registro del servidor.
 */
@Component
public class MailSender {
    private static final Logger log = LoggerFactory.getLogger(MailSender.class);

    private final String apiKey;
    private final String from;
    private final RestClient client;

    public MailSender(@Value("${homesecure.mail.brevo-api-key}") String apiKey,
                      @Value("${homesecure.mail.from}") String from) {
        this.apiKey = apiKey.trim();
        this.from = from.trim();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !from.isEmpty();
    }

    @Async
    public void sendRecoveryCode(String to, String code) {
        if (!isConfigured()) {
            log.warn("Correo sin configurar. Código de recuperación para {}: {}", to, code);
            return;
        }
        send(to, "Tu código de recuperación de HomeSecure",
                "Tu código de verificación es " + code + ". Vence en 15 minutos.");
    }

    @Async
    public void sendAlert(String to, String subject, String text) {
        if (isConfigured()) send(to, subject, text);
        else log.info("Correo sin configurar. Aviso para {}: {}", to, text);
    }

    private void send(String to, String subject, String text) {
        try {
            client.post().uri("https://api.brevo.com/v3/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "sender", Map.of("email", from, "name", "HomeSecure"),
                            "to", List.of(Map.of("email", to)),
                            "subject", subject,
                            "textContent", text))
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException ex) {
            log.error("No se pudo enviar el correo: {}", ex.getMessage());
        }
    }
}
