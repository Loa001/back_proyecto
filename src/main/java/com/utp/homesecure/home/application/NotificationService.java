package com.utp.homesecure.home.application;

import com.utp.homesecure.home.infrastructure.HomeSettingsEntity;
import com.utp.homesecure.monitoring.domain.aggregates.Incident;
import com.utp.homesecure.monitoring.domain.enums.NotificationChannel;
import com.utp.homesecure.notification.MailSender;
import com.utp.homesecure.notification.TelegramSender;
import com.utp.homesecure.user.domain.aggregates.User;
import com.utp.homesecure.user.domain.enums.Role;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class NotificationService {
    private final SettingsService settings;
    private final UserRepository users;
    private final MailSender mail;
    private final TelegramSender telegram;

    public NotificationService(SettingsService settings, UserRepository users, MailSender mail, TelegramSender telegram) {
        this.settings = settings;
        this.users = users;
        this.mail = mail;
        this.telegram = telegram;
    }

    /** Avisa de un incidente confirmado y deja constancia de cada canal. */
    public void notifyIncident(String home, Incident incident, String text) {
        if (!incident.getNotifications().isEmpty()) return;
        List<NotificationChannel> channels = broadcast(home, text);
        incident.requestNotifications(channels);
        channels.forEach(incident::markNotificationSent);
    }

    /** Envía el texto por los canales activos y los devuelve. WEB_PUSH se muestra dentro de la aplicación. */
    public List<NotificationChannel> broadcast(String home, String text) {
        HomeSettingsEntity preferences = settings.get(home);
        List<NotificationChannel> channels = new ArrayList<>();
        if (preferences.isPushNotifications()) channels.add(NotificationChannel.WEB_PUSH);
        if (preferences.isEmailNotifications() && mail.isConfigured()) {
            users.findByHomeAccountId(home).stream()
                    .filter(u -> u.isActive() && u.getRole() != Role.GUEST)
                    .map(User::getEmail)
                    .forEach(email -> mail.sendAlert(email.value(), "Alerta de HomeSecure", text));
            channels.add(NotificationChannel.EMAIL);
        }
        if (preferences.getTelegramChatId() != null && telegram.isConfigured()) {
            telegram.send(preferences.getTelegramChatId(), text);
            channels.add(NotificationChannel.TELEGRAM);
        }
        return channels;
    }
}
