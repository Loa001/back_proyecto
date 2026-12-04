package com.utp.homesecure.monitoring.application.services;

import com.utp.homesecure.home.domain.RuleCondition;
import com.utp.homesecure.home.infrastructure.AutomationRuleRepository;
import com.utp.homesecure.monitoring.domain.aggregates.Device;
import com.utp.homesecure.monitoring.domain.aggregates.Incident;
import com.utp.homesecure.monitoring.domain.enums.DeviceStatus;
import com.utp.homesecure.monitoring.domain.enums.DeviceType;
import com.utp.homesecure.monitoring.domain.enums.IncidentStatus;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;
import com.utp.homesecure.monitoring.domain.enums.Priority;
import com.utp.homesecure.monitoring.domain.repositories.DeviceRepository;
import com.utp.homesecure.monitoring.domain.repositories.IncidentRepository;
import com.utp.homesecure.shared.application.NotFoundException;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class DeviceService {

    public record DeviceData(String code, String name, String description, DeviceType type, String zone,
                             String streamUrl, Integer batteryLevel) {}

    public record OpenIncident(Long id, IncidentType type, String label, IncidentStatus status, Priority priority) {}

    /** state resume lo que pinta la interfaz: OK, ALERT, WARNING, OFFLINE o DISABLED. */
    public record DeviceView(Long id, String code, String name, String description, DeviceType type, String zone,
                             String streamUrl, DeviceStatus status, boolean enabled, Integer batteryLevel,
                             Instant lastCommunicationAt, Instant lastEventAt, String state,
                             List<IncidentType> supportedEvents, OpenIncident openIncident) {}

    private final DeviceRepository devices;
    private final DeviceRegistrationService registration;
    private final IncidentRepository incidents;
    private final AlarmService alarms;
    private final AutomationRuleRepository rules;

    public DeviceService(DeviceRepository devices, DeviceRegistrationService registration,
                         IncidentRepository incidents, AlarmService alarms, AutomationRuleRepository rules) {
        this.devices = devices;
        this.registration = registration;
        this.incidents = incidents;
        this.alarms = alarms;
        this.rules = rules;
    }

    /** Dispositivos visibles para el usuario: los invitados solo ven las cámaras autorizadas. */
    public List<DeviceView> list(User user) {
        List<Device> all = devices.findByOwnerAccountId(user.getHomeAccountId()).stream()
                .filter(d -> user.canControlAlarm() || (d.isCamera() && user.canViewCamera(d.getId())))
                .toList();
        Map<Long, List<Incident>> open = incidents.findOpenByDeviceIds(all.stream().map(Device::getId).toList())
                .stream().collect(Collectors.groupingBy(Incident::getDeviceId));
        return all.stream().map(d -> view(d, open.getOrDefault(d.getId(), List.of()), user.canManageDevices())).toList();
    }

    public DeviceView view(User user, Long id) {
        return list(user).stream().filter(d -> d.id().equals(id)).findFirst()
                .orElseThrow(() -> new NotFoundException("Dispositivo no encontrado"));
    }

    public Device find(String home, Long id) {
        return devices.findById(id)
                .filter(d -> d.getOwnerAccountId().value().equals(home))
                .orElseThrow(() -> new NotFoundException("Dispositivo no encontrado"));
    }

    public Device create(String home, DeviceData data) {
        if (data.type() == null) throw new IllegalArgumentException("Elige el tipo de dispositivo");
        String name = text(data.name(), "El nombre es obligatorio", 150);
        String code = data.code() == null || data.code().isBlank()
                ? nextCode(home, data.type()) : text(data.code(), "El código es obligatorio", 30);
        return registration.register(home, code, name, data.description(), data.type(), data.zone(),
                stream(data.type(), data.streamUrl()), data.batteryLevel());
    }

    public Device update(String home, Long id, DeviceData data) {
        Device device = find(home, id);
        String url = data.streamUrl() == null || data.streamUrl().isBlank()
                ? device.getStreamUrl() : stream(device.getType(), data.streamUrl());
        device.updateDetails(text(data.name(), "El nombre es obligatorio", 150),
                data.description() == null ? device.getDescription() : data.description(), data.zone(), url);
        if (data.batteryLevel() != null) device.reportBattery(data.batteryLevel());
        return devices.update(device);
    }

    public void setEnabled(String home, Long id, boolean enabled) {
        Device device = find(home, id);
        if (device.isEnabled() == enabled) return;
        if (enabled) {
            device.enable();
            device.reportHeartbeat();
        } else {
            device.disable();
        }
        devices.update(device);
    }

    public void delete(String home, Long id) {
        find(home, id);
        Set<Long> open = incidents.findOpenByDeviceIds(List.of(id)).stream()
                .map(Incident::getId).collect(Collectors.toSet());
        alarms.release(home, open);
        rules.deleteByDeviceId(id);
        incidents.deleteByDeviceId(id);
        devices.deleteById(id);
    }

    public List<IncidentType> supportedEvents(Device device) {
        return switch (device.getType()) {
            case CAMERA -> List.of(IncidentType.MOTION_DETECTED, IncidentType.PERSON_DETECTED,
                    IncidentType.VEHICLE_DETECTED, IncidentType.DEVICE_DISCONNECTED);
            case MOTION_SENSOR -> List.of(IncidentType.MOTION_DETECTED, IncidentType.DEVICE_DISCONNECTED);
            case DOOR_WINDOW_SENSOR -> List.of(
                    device.getName().toLowerCase(Locale.ROOT).contains("ventana")
                            ? IncidentType.WINDOW_OPENED : IncidentType.DOOR_OPENED,
                    IncidentType.DEVICE_DISCONNECTED);
            case SMOKE_SENSOR -> List.of(IncidentType.SMOKE_DETECTED, IncidentType.DEVICE_DISCONNECTED);
            case GLASS_BREAK_SENSOR -> List.of(IncidentType.GLASS_BREAK_DETECTED, IncidentType.DEVICE_DISCONNECTED);
            case WATER_LEAK_SENSOR -> List.of(IncidentType.WATER_LEAK_DETECTED, IncidentType.DEVICE_DISCONNECTED);
        };
    }

    public boolean supports(DeviceType type, RuleCondition condition) {
        return switch (condition) {
            case DISCONNECTION -> true;
            case MOTION -> type == DeviceType.CAMERA || type == DeviceType.MOTION_SENSOR;
            case OPENING -> type == DeviceType.DOOR_WINDOW_SENSOR;
            case SMOKE -> type == DeviceType.SMOKE_SENSOR;
            case GLASS_BREAK -> type == DeviceType.GLASS_BREAK_SENSOR;
            case WATER_LEAK -> type == DeviceType.WATER_LEAK_SENSOR;
            case SYSTEM_ARMED, SYSTEM_DISARMED -> false;
        };
    }

    private DeviceView view(Device d, List<Incident> open, boolean showStream) {
        Incident worst = open.stream()
                .max(Comparator.comparing(Incident::getPriority).thenComparing(Incident::getOccurredAt))
                .orElse(null);
        String state;
        if (!d.isEnabled()) state = "DISABLED";
        else if (d.getStatus() == DeviceStatus.DISCONNECTED) state = "OFFLINE";
        else if (worst == null) state = "OK";
        else state = worst.getPriority().compareTo(Priority.HIGH) >= 0 ? "ALERT" : "WARNING";
        return new DeviceView(d.getId(), d.getCode(), d.getName(), d.getDescription(), d.getType(), d.getZone(),
                showStream ? d.getStreamUrl() : null, d.getStatus(), d.isEnabled(), d.getBatteryLevel(),
                d.getLastCommunicationAt(),
                open.stream().map(Incident::getOccurredAt).max(Comparator.naturalOrder()).orElse(null),
                state, supportedEvents(d),
                worst == null ? null : new OpenIncident(worst.getId(), worst.getType(),
                        Labels.of(worst.getType()), worst.getStatus(), worst.getPriority()));
    }

    private String nextCode(String home, DeviceType type) {
        String prefix = type == DeviceType.CAMERA ? "CAM-" : "SNS-";
        int number = 1;
        String code;
        do {
            code = prefix + String.format("%03d", number++);
        } while (devices.existsByOwnerAccountIdAndCode(home, code));
        return code;
    }

    /** Acepta una IP o host y lo convierte en una URL RTSP. */
    private static String stream(DeviceType type, String value) {
        if (type != DeviceType.CAMERA) return null;
        String url = text(value, "Indica la dirección IP o URL RTSP de la cámara", 500);
        if (url.contains("://")) return url;
        return "rtsp://" + url + (url.contains("/") ? "" : "/stream");
    }

    private static String text(String value, String message, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        if (value.trim().length() > max) throw new IllegalArgumentException("El texto supera los " + max + " caracteres");
        return value.trim();
    }
}
