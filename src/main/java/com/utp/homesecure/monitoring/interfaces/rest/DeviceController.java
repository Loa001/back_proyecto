package com.utp.homesecure.monitoring.interfaces.rest;

import com.utp.homesecure.monitoring.application.services.DeviceService;
import com.utp.homesecure.monitoring.application.services.SecurityOperationsService;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;
import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.user.domain.aggregates.User;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    public record EnabledRequest(boolean enabled) {}
    public record EventRequest(IncidentType type) {}

    private final DeviceService devices;
    private final SecurityOperationsService operations;
    private final CurrentUser current;

    public DeviceController(DeviceService devices, SecurityOperationsService operations, CurrentUser current) {
        this.devices = devices;
        this.operations = operations;
        this.current = current;
    }

    @GetMapping
    public List<DeviceService.DeviceView> list() {
        return devices.list(current.require());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceService.DeviceView create(@RequestBody DeviceService.DeviceData data) {
        User user = current.requireDeviceManager();
        return devices.view(user, devices.create(user.getHomeAccountId(), data).getId());
    }

    @PutMapping("/{id}")
    public DeviceService.DeviceView update(@PathVariable Long id, @RequestBody DeviceService.DeviceData data) {
        User user = current.requireDeviceManager();
        devices.update(user.getHomeAccountId(), id, data);
        return devices.view(user, id);
    }

    /** Encender o apagar un dispositivo (administradores y miembros). */
    @PatchMapping("/{id}/enabled")
    public DeviceService.DeviceView setEnabled(@PathVariable Long id, @RequestBody EnabledRequest request) {
        User user = current.requireController();
        devices.setEnabled(user.getHomeAccountId(), id, request.enabled());
        return devices.view(user, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        devices.delete(current.requireDeviceManager().getHomeAccountId(), id);
    }

    /** Simula una detección mientras no haya hardware conectado. */
    @PostMapping("/{id}/events")
    public DeviceService.DeviceView simulate(@PathVariable Long id, @RequestBody EventRequest request) {
        User user = current.requireController();
        operations.report(user.getHomeAccountId(), id, request.type());
        return devices.view(user, id);
    }
}
