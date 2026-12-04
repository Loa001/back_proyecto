package com.utp.homesecure.monitoring.infrastructure.persistence.jpa.repositories;

import com.utp.homesecure.monitoring.domain.enums.IncidentStatus;
import com.utp.homesecure.monitoring.domain.enums.IncidentType;
import com.utp.homesecure.monitoring.infrastructure.persistence.jpa.entities.IncidentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface IncidentJpaRepository extends JpaRepository<IncidentJpaEntity, Long> {
    List<IncidentJpaEntity> findByDevice_Id(Long deviceId);

    List<IncidentJpaEntity> findByDevice_IdInAndStatusInOrderByOccurredAtDesc(
            Collection<Long> deviceIds, Collection<IncidentStatus> statuses);

    List<IncidentJpaEntity> findByDevice_IdAndTypeAndStatusIn(
            Long deviceId, IncidentType type, Collection<IncidentStatus> statuses);
}
