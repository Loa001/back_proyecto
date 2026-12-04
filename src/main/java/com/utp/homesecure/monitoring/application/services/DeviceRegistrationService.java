package com.utp.homesecure.monitoring.application.services;

import com.utp.homesecure.monitoring.application.ports.AccountStatusPort;
import com.utp.homesecure.monitoring.domain.aggregates.Device;
import com.utp.homesecure.monitoring.domain.enums.DeviceType;
import com.utp.homesecure.monitoring.domain.repositories.DeviceRepository;
import com.utp.homesecure.monitoring.domain.valueobjects.OwnerAccountId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeviceRegistrationService {
    private final DeviceRepository devices;
    private final AccountStatusPort accountStatus;

    public DeviceRegistrationService(DeviceRepository devices, AccountStatusPort accountStatus) {
        this.devices = devices;
        this.accountStatus = accountStatus;
    }

    @Transactional
    public Device register(String userAccountId, String code, String name, String description,
                          DeviceType type, String zone, String streamUrl, Integer battery) {
        OwnerAccountId owner = new OwnerAccountId(userAccountId);
        if (!accountStatus.existsAndIsActive(owner.value())) {
            throw new IllegalArgumentException("La cuenta propietaria no existe o está inactiva");
        }
        if (devices.existsByOwnerAccountIdAndCode(owner.value(), code))
            throw new IllegalStateException("Ya existe un dispositivo con el código " + code);
        Device device = new Device(owner, code, name, description, type, zone, streamUrl);
        // No hay hardware real todavía: el dispositivo nace conectado.
        device.reportHeartbeat();
        device.reportBattery(battery);
        return devices.save(device);
    }
}
