package com.utp.homesecure.home.application;

import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.monitoring.application.services.AlarmService;
import com.utp.homesecure.monitoring.application.services.DeviceService;
import com.utp.homesecure.monitoring.domain.enums.DeviceType;
import com.utp.homesecure.user.application.commands.CreateUserCommand;
import com.utp.homesecure.user.application.handlers.commands.UserCommandHandler;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Prepara un hogar nuevo: cuenta administradora, alarma, preferencias y, si se pide, dispositivos de ejemplo. */
@Service
public class HomeSetupService {
    private final UserCommandHandler users;
    private final SettingsService settings;
    private final AlarmService alarms;
    private final DeviceService devices;
    private final ActivityService activity;

    public HomeSetupService(UserCommandHandler users, SettingsService settings, AlarmService alarms,
                            DeviceService devices, ActivityService activity) {
        this.users = users;
        this.settings = settings;
        this.alarms = alarms;
        this.devices = devices;
        this.activity = activity;
    }

    @Transactional
    public User createHome(CreateUserCommand command, boolean sampleDevices) {
        User user = users.registerHome(command);
        String home = user.getHomeAccountId();
        settings.get(home);
        alarms.get(home);
        if (sampleDevices) {
            camera(home, "Cámara Frontal", "Exterior", "192.168.1.10", "Exterior");
            camera(home, "Cámara Entrada", "Exterior", "192.168.1.11", "Exterior");
            camera(home, "Cámara Sala", "Interior", "192.168.1.12", "Interior");
            camera(home, "Cámara Trasera", "Exterior", "192.168.1.13", "Exterior");
            sensor(home, "Puerta Principal", DeviceType.DOOR_WINDOW_SENSOR, "Entrada", 82);
            sensor(home, "Puerta Garaje", DeviceType.DOOR_WINDOW_SENSOR, "Garaje", 95);
            sensor(home, "Ventana Sala", DeviceType.DOOR_WINDOW_SENSOR, "Sala", 100);
            sensor(home, "Ventana Trasera", DeviceType.DOOR_WINDOW_SENSOR, "Cocina", 48);
            sensor(home, "Movimiento Sala", DeviceType.MOTION_SENSOR, "Sala", 76);
            sensor(home, "Movimiento Pasillo", DeviceType.MOTION_SENSOR, "Pasillo", 68);
            sensor(home, "Sensor Humo", DeviceType.SMOKE_SENSOR, "Cocina", 100);
            sensor(home, "Fuga de Agua", DeviceType.WATER_LEAK_SENSOR, "Cuarto de lavado", 12);
            sensor(home, "Rotura de Vidrio", DeviceType.GLASS_BREAK_SENSOR, "Sala", 91);
        }
        activity.record(home, "SYSTEM", Severity.INFO, "Hogar creado",
                "Por " + user.getFirstName() + " " + user.getLastName(), null, null);
        return user;
    }

    private void camera(String home, String name, String zone, String ip, String kind) {
        devices.create(home, new DeviceService.DeviceData(null, name, kind, DeviceType.CAMERA, zone, ip, null));
    }

    private void sensor(String home, String name, DeviceType type, String zone, int battery) {
        devices.create(home, new DeviceService.DeviceData(null, name, "", type, zone, null, battery));
    }
}
