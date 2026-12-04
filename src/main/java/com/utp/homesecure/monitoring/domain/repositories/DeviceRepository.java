package com.utp.homesecure.monitoring.domain.repositories;

import com.utp.homesecure.monitoring.domain.aggregates.Device;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository {
    Device save(Device device);
    Device update(Device device);
    Optional<Device> findById(Long id);
    Optional<Device> findByOwnerAccountIdAndCode(String ownerAccountId, String code);
    List<Device> findByOwnerAccountId(String ownerAccountId);
    boolean existsByOwnerAccountIdAndCode(String ownerAccountId, String code);
    void deleteById(Long id);
}
