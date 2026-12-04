package com.utp.homesecure.monitoring.domain.repositories;

import com.utp.homesecure.monitoring.domain.aggregates.Incident;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository {
    Incident save(Incident incident);
    Incident update(Incident incident);
    Optional<Incident> findById(Long id);
    /** Incidentes abiertos (detectados o confirmados) de un conjunto de dispositivos. */
    List<Incident> findOpenByDeviceIds(Collection<Long> deviceIds);
    Optional<Incident> findOpen(Long deviceId, IncidentType type);
    void deleteByDeviceId(Long deviceId);
}
