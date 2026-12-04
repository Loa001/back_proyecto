package com.utp.homesecure.monitoring.application.services;

import com.utp.homesecure.home.application.ActivityService;
import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.monitoring.domain.aggregates.Alarm;
import com.utp.homesecure.monitoring.domain.enums.AlarmStatus;
import com.utp.homesecure.monitoring.domain.repositories.AlarmRepository;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/** Una alarma por hogar. */
@Service
@Transactional
public class AlarmService {
    private final AlarmRepository alarms;
    private final UserRepository users;
    private final ActivityService activity;

    public AlarmService(AlarmRepository alarms, UserRepository users, ActivityService activity) {
        this.alarms = alarms;
        this.users = users;
        this.activity = activity;
    }

    public Alarm get(String home) {
        return alarms.findByOwnerAccountId(home).orElseGet(() -> {
            Alarm alarm = new Alarm("Alarma principal");
            alarm.assignOwner(home);
            return alarms.save(alarm);
        });
    }

    public Alarm arm(String home, Long userId) {
        Alarm alarm = get(home);
        if (alarm.getStatus() != AlarmStatus.DISARMED) throw new IllegalStateException("El sistema ya está activado");
        alarm.arm(userId);
        return alarms.update(alarm);
    }

    public Alarm disarm(String home, Long userId) {
        Alarm alarm = get(home);
        if (alarm.getStatus() == AlarmStatus.DISARMED) throw new IllegalStateException("El sistema ya está desactivado");
        alarm.disarm(userId);
        return alarms.update(alarm);
    }

    public Alarm panic(String home, Long userId) {
        Alarm alarm = get(home);
        if (alarm.getStatus() == AlarmStatus.TRIGGERED) throw new IllegalStateException("La sirena ya está sonando");
        alarm.triggerManually(userId);
        return alarms.update(alarm);
    }

    /** Hace sonar la sirena por un incidente o una automatización. */
    public void sound(String home, Long incidentId) {
        Alarm alarm = get(home);
        if (alarm.getStatus() == AlarmStatus.TRIGGERED) return;
        if (alarm.isArmed() && incidentId != null) {
            alarm.trigger(incidentId);
        } else {
            alarm.triggerManually(users.findByAccountId(home).orElseThrow().getId());
        }
        alarms.update(alarm);
        activity.record(home, "ALARM", Severity.HIGH, "Sirena activada", "Alarma principal", incidentId, null);
    }

    /** Suelta la referencia a incidentes que van a borrarse. */
    public void release(String home, Set<Long> incidentIds) {
        Alarm alarm = get(home);
        if (alarm.getTriggeredByIncidentId() != null && incidentIds.contains(alarm.getTriggeredByIncidentId())) {
            alarm.disarm(users.findByAccountId(home).orElseThrow().getId());
            alarms.update(alarm);
        }
    }
}
