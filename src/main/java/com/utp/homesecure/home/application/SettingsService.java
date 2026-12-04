package com.utp.homesecure.home.application;

import com.utp.homesecure.home.infrastructure.HomeSettingsEntity;
import com.utp.homesecure.home.infrastructure.HomeSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.HexFormat;

@Service
@Transactional
public class SettingsService {
    private final HomeSettingsRepository repository;
    private final SecureRandom random = new SecureRandom();

    public SettingsService(HomeSettingsRepository repository) { this.repository = repository; }

    public HomeSettingsEntity get(String homeAccountId) {
        return repository.findById(homeAccountId).orElseGet(() -> {
            HomeSettingsEntity settings = new HomeSettingsEntity();
            settings.setHomeAccountId(homeAccountId);
            settings.setDeviceKey(newKey());
            return repository.save(settings);
        });
    }

    public HomeSettingsEntity regenerateKey(String homeAccountId) {
        HomeSettingsEntity settings = get(homeAccountId);
        settings.setDeviceKey(newKey());
        return settings;
    }

    private String newKey() {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
