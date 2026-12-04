package com.utp.homesecure.monitoring.infrastructure.persistence.jpa.repositories;

import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.entities.DeviceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceJpaRepository extends JpaRepository<DeviceJpaEntity, Long> {
    Optional<DeviceJpaEntity> findByOwnerAccountIdAndCodeIgnoreCase(String ownerAccountId, String code);
    List<DeviceJpaEntity> findByOwnerAccountIdOrderById(String ownerAccountId);
    boolean existsByOwnerAccountIdAndCodeIgnoreCase(String ownerAccountId, String code);
}
