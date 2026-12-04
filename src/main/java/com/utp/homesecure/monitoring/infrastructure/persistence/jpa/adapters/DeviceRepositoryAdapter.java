package com.utp.homesecure.monitoring.infrastructure.persistence.jpa.adapters;

import com.utp.homesecure.monitoring.domain.aggregates.Device;
import com.utp.homesecure.monitoring.domain.repositories.DeviceRepository;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.mappers.DevicePersistenceMapper;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.repositories.DeviceJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class DeviceRepositoryAdapter implements DeviceRepository {
    private final DeviceJpaRepository repo;
    private final DevicePersistenceMapper mapper;

    public DeviceRepositoryAdapter(DeviceJpaRepository r, DevicePersistenceMapper m) {
        repo = r;
        mapper = m;
    }

    @Override public Device save(Device d) {
        return mapper.toDomain(repo.save(mapper.toEntity(d)));
    }

    @Override public Device update(Device d) {
        return save(d);
    }

    @Override public Optional<Device> findById(Long id) {
        return repo.findById(id).map(mapper::toDomain);
    }

    @Override public Optional<Device> findByOwnerAccountIdAndCode(String owner, String code) {
        return repo.findByOwnerAccountIdAndCodeIgnoreCase(owner, code).map(mapper::toDomain);
    }

    @Override public List<Device> findByOwnerAccountId(String ownerAccountId) {
        return repo.findByOwnerAccountIdOrderById(ownerAccountId).stream().map(mapper::toDomain).toList();
    }

    @Override public boolean existsByOwnerAccountIdAndCode(String owner, String code) {
        return repo.existsByOwnerAccountIdAndCodeIgnoreCase(owner, code);
    }

    @Override public void deleteById(Long id) {
        repo.deleteById(id);
    }
}
