package com.utp.homesecure.home.interfaces;

import com.utp.homesecure.home.application.ActivityService;
import com.utp.homesecure.home.application.SettingsService;
import com.utp.homesecure.home.domain.HomeMode;
import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.home.infrastructure.HomeSettingsEntity;
import com.utp.homesecure.notification.MailSender;
import com.utp.homesecure.notification.TelegramSender;
import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {

    public record SettingsView(HomeMode mode, boolean pushNotifications, boolean emailNotifications,
                               boolean sirenOnHigh, boolean continuousRecording, String telegramChatId,
                               String deviceKey, boolean mailAvailable, boolean telegramAvailable) {}

    /** Todos los campos son opcionales: solo se modifica lo que llega. */
    public record SettingsRequest(HomeMode mode, Boolean pushNotifications, Boolean emailNotifications,
                                  Boolean sirenOnHigh, Boolean continuousRecording, String telegramChatId) {}

    private final SettingsService settings;
    private final CurrentUser current;
    private final ActivityService activity;
    private final MailSender mail;
    private final TelegramSender telegram;

    public SettingsController(SettingsService settings, CurrentUser current, ActivityService activity,
                              MailSender mail, TelegramSender telegram) {
        this.settings = settings;
        this.current = current;
        this.activity = activity;
        this.mail = mail;
        this.telegram = telegram;
    }

    @GetMapping
    @Transactional
    public SettingsView get() {
        User user = current.require();
        return view(settings.get(user.getHomeAccountId()), user);
    }

    @PatchMapping
    @Transactional
    public SettingsView update(@RequestBody SettingsRequest request) {
        User user = current.requireController();
        HomeSettingsEntity s = settings.get(user.getHomeAccountId());
        if (request.mode() != null && request.mode() != s.getMode()) {
            s.setMode(request.mode());
            activity.record(s.getHomeAccountId(), "SYSTEM", Severity.INFO,
                    "Modo cambiado a " + label(request.mode()), "Por " + user.getFirstName(), null, null);
        }
        if (request.pushNotifications() != null) s.setPushNotifications(request.pushNotifications());
        if (request.emailNotifications() != null) s.setEmailNotifications(request.emailNotifications());
        if (request.sirenOnHigh() != null) s.setSirenOnHigh(request.sirenOnHigh());
        if (request.continuousRecording() != null) s.setContinuousRecording(request.continuousRecording());
        if (request.telegramChatId() != null) {
            String chat = request.telegramChatId().trim();
            if (!chat.isEmpty() && !chat.matches("-?\\d{3,20}|@\\w{3,32}"))
                throw new IllegalArgumentException("El chat de Telegram debe ser un número o un @canal");
            s.setTelegramChatId(chat.isEmpty() ? null : chat);
        }
        return view(s, user);
    }

    @PostMapping("/device-key")
    @Transactional
    public Map<String, String> regenerateKey() {
        User user = current.requireDeviceManager();
        return Map.of("deviceKey", settings.regenerateKey(user.getHomeAccountId()).getDeviceKey());
    }

    private SettingsView view(HomeSettingsEntity s, User user) {
        return new SettingsView(s.getMode(), s.isPushNotifications(), s.isEmailNotifications(), s.isSirenOnHigh(),
                s.isContinuousRecording(), user.canControlAlarm() ? s.getTelegramChatId() : null,
                user.canManageDevices() ? s.getDeviceKey() : null,
                mail.isConfigured(), telegram.isConfigured());
    }

    private static String label(HomeMode mode) {
        return switch (mode) {
            case HOME -> "Casa";
            case NIGHT -> "Noche";
            case VACATION -> "Casa de vacaciones";
            case BUSINESS -> "Negocio";
        };
    }
}
