package com.utp.homesecure.home.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HomeSettingsRepository extends JpaRepository<HomeSettingsEntity, String> {
    Optional<HomeSettingsEntity> findByDeviceKey(String deviceKey);
}
