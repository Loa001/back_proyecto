package com.utp.homesecure.monitoring.infrastructure.persistence.jpa.adapters;

import com.utp.homesecure.monitoring.domain.aggregates.Incident;
import com.utp.homesecure.monitoring.domain.enums.IncidentStatus;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;
import com.utp.homesecure.monitoring.domain.repositories.IncidentRepository;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.entities.DeviceJpaEntity;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.entities.IncidentJpaEntity;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.mappers.IncidentPersistenceMapper;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.repositories.DeviceJpaRepository;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.repositories.IncidentJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class IncidentRepositoryAdapter implements IncidentRepository {

    private static final List<IncidentStatus> OPEN = List.of(IncidentStatus.DETECTED, IncidentStatus.CONFIRMED);

    private final IncidentJpaRepository repo;
    private final IncidentPersistenceMapper mapper;
    private final DeviceJpaRepository deviceRepo;

    public IncidentRepositoryAdapter(
            IncidentJpaRepository repo,
            IncidentPersistenceMapper mapper,
            DeviceJpaRepository deviceRepo) {
        this.repo = repo;
        this.mapper = mapper;
        this.deviceRepo = deviceRepo;
    }

    @Override
    public Incident save(Incident incident) {
        DeviceJpaEntity device = deviceRepo.findById(incident.getDeviceId())
                .orElseThrow(() -> new IllegalArgumentException("Device not found: " + incident.getDeviceId()));
        IncidentJpaEntity entity = mapper.toEntity(incident, device);
        return mapper.toDomain(repo.save(entity));
    }

    @Override
    public Incident update(Incident incident) {
        return save(incident);
    }

    @Override
    public Optional<Incident> findById(Long id) {
        return repo.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Incident> findOpenByDeviceIds(Collection<Long> deviceIds) {
        if (deviceIds.isEmpty()) return List.of();
        return repo.findByDevice_IdInAndStatusInOrderByOccurredAtDesc(deviceIds, OPEN)
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Incident> findOpen(Long deviceId, IncidentType type) {
        return repo.findByDevice_IdAndTypeAndStatusIn(deviceId, type, OPEN)
                .stream().findFirst().map(mapper::toDomain);
    }

    @Override
    public void deleteByDeviceId(Long deviceId) {
        repo.deleteAll(repo.findByDevice_Id(deviceId));
        repo.flush();
    }
}
