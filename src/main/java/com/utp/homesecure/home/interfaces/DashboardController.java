package com.utp.homesecure.home.interfaces;

import com.utp.homesecure.home.application.SettingsService;
import com.utp.homesecure.home.domain.HomeMode;
import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.home.infrastructure.ActivityEntity;
import com.utp.homesecure.home.infrastructure.ActivityRepository;
import com.utp.homesecure.monitoring.application.services.AlarmService;
import com.utp.homesecure.monitoring.application.services.DeviceService;
import com.utp.homesecure.monitoring.domain.enums.AlarmStatus;
import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.List;
import java.util.Map;

@RestController
public class DashboardController {

    public record Status(AlarmStatus alarm, HomeMode mode, int openAlerts, boolean pushEnabled, Long latestAlertId,
                         String latestAlert) {}
    public record Recent(Long id, String category, String title, String source, Severity severity, Instant occurredAt) {}
    public record Dashboard(Status status, List<DeviceService.DeviceView> devices, List<Recent> recent,
                            long alertsToday, int[] hourly) {}

    private final CurrentUser current;
    private final AlarmService alarms;
    private final SettingsService settings;
    private final DeviceService devices;
    private final ActivityRepository activity;
    private final ZoneId zone;

    public DashboardController(CurrentUser current, AlarmService alarms, SettingsService settings,
                               DeviceService devices, ActivityRepository activity,
                               @Value("${homesecure.timezone}") String zone) {
        this.current = current;
        this.alarms = alarms;
        this.settings = settings;
        this.devices = devices;
        this.activity = activity;
        this.zone = ZoneId.of(zone);
    }

    @GetMapping("/api/v1/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    /** Resumen ligero que consultan todas las páginas para la cabecera y el menú lateral. */
    @GetMapping("/api/v1/status")
    @Transactional
    public Status status() {
        return status(current.require());
    }

    @GetMapping("/api/v1/dashboard")
    @Transactional
    public Dashboard dashboard() {
        User user = current.require();
        String home = user.getHomeAccountId();
        List<DeviceService.DeviceView> visible = devices.list(user);
        if (!user.canControlAlarm())
            return new Dashboard(status(user), visible, List.of(), 0, new int[24]);
        LocalDate today = LocalDate.now(zone);
        int[] hourly = new int[24];
        long alerts = 0;
        for (ActivityEntity e : activity.findByHomeAccountIdAndOccurredAtGreaterThanEqual(
                home, today.atStartOfDay(zone).toInstant())) {
            hourly[e.getOccurredAt().atZone(zone).getHour()]++;
            if (e.getSeverity() != Severity.INFO) alerts++;
        }
        List<Recent> recent = activity.findTop5ByHomeAccountIdOrderByOccurredAtDescIdDesc(home).stream()
                .map(e -> new Recent(e.getId(), e.getCategory(), e.getTitle(), e.getSource(), e.getSeverity(),
                        e.getOccurredAt()))
                .toList();
        return new Dashboard(status(user), visible, recent, alerts, hourly);
    }

    private Status status(User user) {
        String home = user.getHomeAccountId();
        var preferences = settings.get(home);
        var open = devices.list(user).stream().filter(d -> d.openIncident() != null).toList();
        var latest = open.stream().max(java.util.Comparator.comparing(
                (DeviceService.DeviceView d) -> d.openIncident().id()));
        return new Status(alarms.get(home).getStatus(), preferences.getMode(), open.size(),
                preferences.isPushNotifications(),
                latest.map(d -> d.openIncident().id()).orElse(null),
                latest.map(d -> d.openIncident().label() + " · " + d.name()).orElse(null));
    }
}
