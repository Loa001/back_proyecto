package com.utp.homesecure.home.interfaces;

import com.utp.homesecure.home.infrastructure.SupportMessageEntity;
import com.utp.homesecure.home.infrastructure.SupportMessageRepository;
import com.utp.homesecure.notification.MailSender;
import com.utp.homesecure.security.application.AttemptLimiter;
import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/support")
public class SupportController {

    public record SupportRequest(String phone, String message) {}

    private final SupportMessageRepository messages;
    private final CurrentUser current;
    private final MailSender mail;
    private final AttemptLimiter limiter;
    private final String supportTo;

    public SupportController(SupportMessageRepository messages, CurrentUser current, MailSender mail,
                             AttemptLimiter limiter, @Value("${homesecure.mail.support-to}") String supportTo) {
        this.messages = messages;
        this.current = current;
        this.mail = mail;
        this.limiter = limiter;
        this.supportTo = supportTo.trim();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> send(@RequestBody SupportRequest request) {
        User user = current.require();
        limiter.check("support:" + user.getAccountId().userAccountId(), 5);
        String phone = request.phone() == null ? "" : request.phone().trim();
        String text = request.message() == null ? "" : request.message().trim();
        if (phone.isEmpty() || phone.length() > 30) throw new IllegalArgumentException("Indica un número de contacto válido");
        if (text.isEmpty() || text.length() > 1000) throw new IllegalArgumentException("Escribe un mensaje de hasta 1000 caracteres");
        SupportMessageEntity message = new SupportMessageEntity();
        message.setAccountId(user.getAccountId().userAccountId());
        message.setPhone(phone);
        message.setMessage(text);
        message.setCreatedAt(Instant.now());
        messages.save(message);
        if (!supportTo.isEmpty())
            mail.sendAlert(supportTo, "Soporte HomeSecure",
                    user.getEmail().value() + " (" + phone + "): " + text);
        return Map.of("message", "Mensaje recibido. Te contactaremos pronto");
    }
}
