package com.utp.homesecure.home.domain;

import java.time.LocalTime;

public enum RuleSchedule {
    ALWAYS, NIGHT, ARMED;

    /** NIGHT cubre de 22:00 a 06:00. */
    public boolean matches(LocalTime now, boolean armed) {
        return switch (this) {
            case ALWAYS -> true;
            case NIGHT -> !now.isBefore(LocalTime.of(22, 0)) || now.isBefore(LocalTime.of(6, 0));
            case ARMED -> armed;
        };
    }
}
