package com.utp.homesecure.home.infrastructure;

import com.utp.homesecure.home.domain.Severity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Registro de eventos. Guarda textos para que el historial sobreviva al borrado de dispositivos. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "activity_log", indexes = @Index(name = "ix_activity_home_time", columnList = "home_account_id,occurred_at"))
public class ActivityEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "home_account_id", nullable = false, length = 36)
    private String homeAccountId;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 200)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Severity severity;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "incident_id")
    private Long incidentId;

    @Column(name = "device_id")
    private Long deviceId;
}
