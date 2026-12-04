package com.utp.homesecure.monitoring.interfaces.rest;

import com.utp.homesecure.monitoring.application.services.SecurityOperationsService;
import com.utp.homesecure.monitoring.domain.aggregates.Alarm;
import com.utp.homesecure.monitoring.domain.enums.AlarmStatus;
import com.utp.homesecure.security.application.CurrentUser;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/alarm")
public class AlarmController {

    public record AlarmView(AlarmStatus status, Instant lastChangedAt) {
        static AlarmView of(Alarm alarm) {
            return new AlarmView(alarm.getStatus(), alarm.getLastChangedAt());
        }
    }

    private final SecurityOperationsService operations;
    private final CurrentUser current;

    public AlarmController(SecurityOperationsService operations, CurrentUser current) {
        this.operations = operations;
        this.current = current;
    }

    @PostMapping("/arm")
    public AlarmView arm() {
        return AlarmView.of(operations.arm(current.requireController()));
    }

    @PostMapping("/disarm")
    public AlarmView disarm() {
        return AlarmView.of(operations.disarm(current.requireController()));
    }

    @PostMapping("/panic")
    public AlarmView panic() {
        return AlarmView.of(operations.panic(current.requireController()));
    }
}
