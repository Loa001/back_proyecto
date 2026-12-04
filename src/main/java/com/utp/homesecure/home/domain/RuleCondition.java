package com.utp.homesecure.home.domain;

import com.utp.homesecure.monitoring.domain.enums.IncidentType;

public enum RuleCondition {
    MOTION, OPENING, SMOKE, GLASS_BREAK, WATER_LEAK, DISCONNECTION, SYSTEM_ARMED, SYSTEM_DISARMED;

    public boolean isSystem() {
        return this == SYSTEM_ARMED || this == SYSTEM_DISARMED;
    }

    public static RuleCondition of(IncidentType type) {
        return switch (type) {
            case MOTION_DETECTED, PERSON_DETECTED, VEHICLE_DETECTED -> MOTION;
            case DOOR_OPENED, WINDOW_OPENED -> OPENING;
            case SMOKE_DETECTED -> SMOKE;
            case GLASS_BREAK_DETECTED -> GLASS_BREAK;
            case WATER_LEAK_DETECTED -> WATER_LEAK;
            case DEVICE_DISCONNECTED -> DISCONNECTION;
        };
    }
}
