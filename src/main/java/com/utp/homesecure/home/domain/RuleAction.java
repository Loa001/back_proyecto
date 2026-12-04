package com.utp.homesecure.home.domain;

public enum RuleAction {
    SOUND_ALARM("Sonar alarma"),
    NOTIFY("Enviar notificación"),
    LIGHTS_ON("Encender luces"),
    LOCK_DOOR("Bloquear puerta"),
    RECORD_CLIP("Grabar clip de 30s"),
    STOP_RECORDING("Detener grabación");

    private final String label;

    RuleAction(String label) { this.label = label; }

    public String label() { return label; }
}
