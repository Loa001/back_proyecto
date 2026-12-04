package com.utp.homesecure.monitoring.application.services;

import com.utp.homesecure.home.application.ActivityService;
import com.utp.homesecure.home.application.AutomationService;
import com.utp.homesecure.home.application.NotificationService;
import com.utp.homesecure.home.application.SettingsService;
import com.utp.homesecure.home.domain.HomeMode;
import com.utp.homesecure.home.domain.RuleCondition;
import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.home.infrastructure.HomeSettingsEntity;
import com.utp.homesecure.monitoring.domain.aggregates.Alarm;
import com.utp.homesecure.monitoring.domain.aggregates.Device;
import com.utp.homesecure.monitoring.domain.aggregates.Incident;
import com.utp.homesecure.monitoring.domain.enums.AlarmStatus;
import com.utp.homesecure.monitoring.domain.enums.DeviceStatus;
import com.utp.homesecure.monitoring.domain.enums.IncidentStatus;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;
import com.utp.homesecure.monitoring.domain.enums.Priority;
import com.utp.homesecure.monitoring.domain.repositories.DeviceRepository;
import com.utp.homesecure.monitoring.domain.repositories.IncidentRepository;
import com.utp.homesecure.shared.application.NotFoundException;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso centrales: detecciones, ciclo de vida de incidentes y control de la alarma. */
@Service
@Transactional
public class SecurityOperationsService {
    private final DeviceService deviceService;
    private final DeviceRepository devices;
    private final IncidentRepository incidents;
    private final AlarmService alarms;
    private final SettingsService settings;
    private final ActivityService activity;
    private final NotificationService notifications;
    private final AutomationService automations;

    public SecurityOperationsService(DeviceService deviceService, DeviceRepository devices,
                                     IncidentRepository incidents, AlarmService alarms, SettingsService settings,
                                     ActivityService activity, NotificationService notifications,
                                     AutomationService automations) {
        this.deviceService = deviceService;
        this.devices = devices;
        this.incidents = incidents;
        this.alarms = alarms;
        this.settings = settings;
        this.activity = activity;
        this.notifications = notifications;
        this.automations = automations;
    }

    // ---------- Alarma ----------

    public Alarm arm(User user) {
        Alarm alarm = alarms.arm(user.getHomeAccountId(), user.getId());
        systemChange(user, "Sistema activado", Severity.INFO, RuleCondition.SYSTEM_ARMED, true);
        return alarm;
    }

    public Alarm disarm(User user) {
        Alarm alarm = alarms.disarm(user.getHomeAccountId(), user.getId());
        systemChange(user, "Sistema desactivado", Severity.INFO, RuleCondition.SYSTEM_DISARMED, false);
        return alarm;
    }

    public Alarm panic(User user) {
        Alarm alarm = alarms.panic(user.getHomeAccountId(), user.getId());
        activity.record(user.getHomeAccountId(), "ALARM", Severity.HIGH, "Sirena activada manualmente",
                "Por " + fullName(user), null, null);
        notifications.broadcast(user.getHomeAccountId(), "HomeSecure: sirena activada por " + fullName(user));
        return alarm;
    }

    private void systemChange(User user, String title, Severity severity, RuleCondition condition, boolean armed) {
        activity.record(user.getHomeAccountId(), "ALARM", severity, title, "Por " + fullName(user), null, null);
        automations.run(user.getHomeAccountId(), condition, null, null, armed);
    }

    // ---------- Dispositivos ----------

    /** Una detección de un dispositivo (hardware real o simulación desde la interfaz). */
    public void report(String home, Long deviceId, IncidentType type) {
        Device device = deviceService.find(home, deviceId);
        if (type == null || !deviceService.supportedEvents(device).contains(type))
            throw new IllegalArgumentException("Ese evento no corresponde a este dispositivo");
        if (!device.isEnabled()) throw new IllegalStateException("El dispositivo está apagado");

        if (type == IncidentType.DEVICE_DISCONNECTED) device.markDisconnected();
        else reconnect(home, device);
        devices.update(device);

        if (incidents.findOpen(deviceId, type).isPresent()) return;

        HomeSettingsEntity preferences = settings.get(home);
        Alarm alarm = alarms.get(home);
        boolean armed = alarm.getStatus() != AlarmStatus.DISARMED;
        Priority priority = priority(type, armed, preferences.getMode());
        Incident incident = incidents.save(new Incident(deviceId, type, priority,
                Labels.of(type) + " en " + device.getName()));
        activity.record(home, "INCIDENT", Severity.of(priority), Labels.of(type), device.getName(),
                incident.getId(), deviceId);

        // Humo, agua y vidrio roto son emergencias aunque el sistema esté desactivado.
        boolean emergency = type == IncidentType.SMOKE_DETECTED || type == IncidentType.WATER_LEAK_DETECTED
                || type == IncidentType.GLASS_BREAK_DETECTED;
        if (emergency || (armed && type != IncidentType.DEVICE_DISCONNECTED)) {
            incident = confirm(home, incident, device, preferences, armed);
        }
        automations.run(home, RuleCondition.of(type), deviceId, incident.getId(), armed);
    }

    /** Señal periódica de un dispositivo. */
    public void heartbeat(String home, Long deviceId, Integer battery) {
        Device device = deviceService.find(home, deviceId);
        if (!device.isEnabled()) throw new IllegalStateException("El dispositivo está apagado");
        Integer previous = device.getBatteryLevel();
        reconnect(home, device);
        if (battery != null) {
            device.reportBattery(battery);
            if (battery < 20 && (previous == null || previous >= 20))
                activity.record(home, "DEVICE", Severity.LOW, "Batería baja", device.getName(), null, deviceId);
        }
        devices.update(device);
    }

    private void reconnect(String home, Device device) {
        boolean wasDown = device.getStatus() == DeviceStatus.DISCONNECTED;
        device.reportHeartbeat();
        if (!wasDown) return;
        incidents.findOpen(device.getId(), IncidentType.DEVICE_DISCONNECTED).ifPresent(this::finish);
        activity.record(home, "DEVICE", Severity.INFO, "Dispositivo reconectado", device.getName(), null, device.getId());
    }

    // ---------- Incidentes ----------

    public void confirmIncident(User user, Long incidentId) {
        String home = user.getHomeAccountId();
        Incident incident = findIncident(home, incidentId);
        if (incident.getStatus() != IncidentStatus.DETECTED)
            throw new IllegalStateException("Este incidente ya fue atendido");
        Device device = deviceService.find(home, incident.getDeviceId());
        confirm(home, incident, device, settings.get(home), alarms.get(home).isArmed());
        activity.record(home, "INCIDENT", Severity.INFO, "Incidente confirmado: " + Labels.of(incident.getType()),
                "Por " + fullName(user), incidentId, device.getId());
    }

    /** Cierra un incidente: falsa alarma si no estaba confirmado, resuelto si lo estaba. */
    public void closeIncident(User user, Long incidentId) {
        String home = user.getHomeAccountId();
        Incident incident = findIncident(home, incidentId);
        if (!incident.isOpen()) throw new IllegalStateException("Este incidente ya está cerrado");
        boolean confirmed = incident.getStatus() == IncidentStatus.CONFIRMED;
        finish(incident);
        if (incident.getType() == IncidentType.DEVICE_DISCONNECTED) {
            Device device = deviceService.find(home, incident.getDeviceId());
            if (device.isEnabled()) {
                device.reportHeartbeat();
                devices.update(device);
            }
        }
        activity.record(home, "INCIDENT", Severity.INFO,
                (confirmed ? "Incidente resuelto: " : "Falsa alarma descartada: ") + Labels.of(incident.getType()),
                "Por " + fullName(user), incidentId, incident.getDeviceId());
    }

    private Incident confirm(String home, Incident incident, Device device, HomeSettingsEntity preferences,
                             boolean armed) {
        incident.confirm();
        notifications.notifyIncident(home, incident,
                "HomeSecure: " + Labels.of(incident.getType()) + " en " + device.getName());
        Incident saved = incidents.update(incident);
        boolean serious = incident.getPriority().compareTo(Priority.HIGH) >= 0;
        if (preferences.isSirenOnHigh() && serious && armed) alarms.sound(home, saved.getId());
        return saved;
    }

    private void finish(Incident incident) {
        if (incident.getStatus() == IncidentStatus.CONFIRMED) incident.resolve();
        else incident.dismiss();
        incidents.update(incident);
    }

    private Incident findIncident(String home, Long id) {
        Incident incident = incidents.findById(id)
                .orElseThrow(() -> new NotFoundException("Incidente no encontrado"));
        deviceService.find(home, incident.getDeviceId());
        return incident;
    }

    private static Priority priority(IncidentType type, boolean armed, HomeMode mode) {
        boolean watchful = mode == HomeMode.VACATION || mode == HomeMode.NIGHT;
        return switch (type) {
            case SMOKE_DETECTED -> Priority.CRITICAL;
            case GLASS_BREAK_DETECTED -> Priority.HIGH;
            case WATER_LEAK_DETECTED -> Priority.MEDIUM;
            case DOOR_OPENED -> armed ? Priority.HIGH : Priority.MEDIUM;
            case WINDOW_OPENED, MOTION_DETECTED -> armed ? Priority.HIGH : watchful ? Priority.MEDIUM : Priority.LOW;
            case PERSON_DETECTED -> armed ? Priority.HIGH : Priority.MEDIUM;
            case VEHICLE_DETECTED -> armed && watchful ? Priority.HIGH : armed ? Priority.MEDIUM : Priority.LOW;
            case DEVICE_DISCONNECTED -> armed ? Priority.MEDIUM : Priority.LOW;
        };
    }

    private static String fullName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }
}
