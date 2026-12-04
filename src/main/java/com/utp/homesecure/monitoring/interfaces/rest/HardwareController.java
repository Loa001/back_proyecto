package com.utp.homesecure.monitoring.interfaces.rest;

import com.utp.homesecure.home.infrastructure.HomeSettingsRepository;
import com.utp.homesecure.monitoring.application.services.SecurityOperationsService;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;
import com.utp.homesecure.monitoring.domain.repositories.DeviceRepository;
import com.utp.homesecure.shared.application.NotFoundException;
import com.utp.homesecure.shared.application.UnauthorizedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Entrada para dispositivos reales (ESP32, Raspberry Pi, etc.). Se autentican con la clave del hogar
 * en la cabecera X-Device-Key.
 */
@RestController
@RequestMapping("/api/v1/hardware")
public class HardwareController {

    /** event vacío significa "sigo conectado". */
    public record HardwareReport(String code, IncidentType event, Integer batteryLevel) {}

    private final HomeSettingsRepository settings;
    private final DeviceRepository devices;
    private final SecurityOperationsService operations;

    public HardwareController(HomeSettingsRepository settings, DeviceRepository devices,
                              SecurityOperationsService operations) {
        this.settings = settings;
        this.devices = devices;
        this.operations = operations;
    }

    @PostMapping("/report")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void report(@RequestHeader(value = "X-Device-Key", required = false) String key,
                       @RequestBody HardwareReport report) {
        String home = (key == null ? java.util.Optional.<String>empty()
                : settings.findByDeviceKey(key).map(s -> s.getHomeAccountId()))
                .orElseThrow(() -> new UnauthorizedException("Clave de dispositivo no válida"));
        Long deviceId = devices.findByOwnerAccountIdAndCode(home, String.valueOf(report.code()))
                .orElseThrow(() -> new NotFoundException("Dispositivo no encontrado"))
                .getId();
        if (report.event() != IncidentType.DEVICE_DISCONNECTED)
            operations.heartbeat(home, deviceId, report.batteryLevel());
        if (report.event() != null) operations.report(home, deviceId, report.event());
    }
}
