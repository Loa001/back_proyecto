package com.utp.homesecure.monitoring.application.services;

import com.utp.homesecure.monitoring.domain.enums.IncidentType;

public final class Labels {
    private Labels() {}

    public static String of(IncidentType type) {
        return switch (type) {
            case MOTION_DETECTED -> "Movimiento detectado";
            case PERSON_DETECTED -> "Persona detectada";
            case VEHICLE_DETECTED -> "Vehículo detectado";
            case DOOR_OPENED -> "Puerta abierta";
            case WINDOW_OPENED -> "Ventana abierta";
            case SMOKE_DETECTED -> "Humo detectado";
            case GLASS_BREAK_DETECTED -> "Vidrio roto";
            case WATER_LEAK_DETECTED -> "Fuga de agua";
            case DEVICE_DISCONNECTED -> "Dispositivo desconectado";
        };
    }
}
