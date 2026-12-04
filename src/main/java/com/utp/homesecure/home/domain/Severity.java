package com.utp.homesecure.home.domain;

import com.utp.homesecure.monitoring.domain.enums.Priority;

public enum Severity {
    HIGH, MEDIUM, LOW, INFO;

    public static Severity of(Priority priority) {
        return switch (priority) {
            case CRITICAL, HIGH -> HIGH;
            case MEDIUM -> MEDIUM;
            case LOW -> LOW;
        };
    }
}
