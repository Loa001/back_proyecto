package com.utp.homesecure.home.application;

import com.utp.homesecure.home.domain.RuleCondition;
import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.home.infrastructure.AutomationRuleEntity;
import com.utp.homesecure.home.infrastructure.AutomationRuleRepository;
import com.utp.homesecure.monitoring.application.services.AlarmService;
import com.utp.homesecure.monitoring.domain.aggregates.Alarm;
import com.utp.homesecure.monitoring.domain.enums.AlarmStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.ZoneId;

/** Motor de reglas "si esto pasa, entonces haz esto". */
@Service
@Transactional
public class AutomationService {
    private final AutomationRuleRepository rules;
    private final AlarmService alarms;
    private final ActivityService activity;
    private final NotificationService notifications;
    private final ZoneId zone;

    public AutomationService(AutomationRuleRepository rules, AlarmService alarms, ActivityService activity,
                             NotificationService notifications, @Value("${homesecure.timezone}") String zone) {
        this.rules = rules;
        this.alarms = alarms;
        this.activity = activity;
        this.notifications = notifications;
        this.zone = ZoneId.of(zone);
    }

    /** deviceId e incidentId son nulos para los cambios de estado del sistema. */
    public void run(String home, RuleCondition condition, Long deviceId, Long incidentId, boolean wasArmed) {
        LocalTime now = LocalTime.now(zone);
        for (AutomationRuleEntity rule : rules.findByHomeAccountIdOrderById(home)) {
            if (!rule.isEnabled() || rule.getCondition() != condition) continue;
            if (!condition.isSystem() && !rule.getDeviceId().equals(deviceId)) continue;
            if (!rule.getSchedule().matches(now, wasArmed)) continue;
            execute(home, rule, incidentId);
        }
    }

    private void execute(String home, AutomationRuleEntity rule, Long incidentId) {
        activity.record(home, "AUTOMATION", Severity.INFO,
                "Automatización ejecutada: " + rule.getAction().label(), rule.getName(), null, rule.getDeviceId());
        switch (rule.getAction()) {
            case SOUND_ALARM -> {
                Alarm alarm = alarms.get(home);
                if (alarm.getStatus() != AlarmStatus.TRIGGERED) alarms.sound(home, incidentId);
            }
            case NOTIFY -> notifications.broadcast(home, "HomeSecure: se ejecutó la regla \"" + rule.getName() + "\"");
            // Luces, cerraduras y grabación dependen de hardware externo: quedan registradas en el historial.
            default -> { }
        }
    }
}
