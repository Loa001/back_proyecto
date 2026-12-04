package com.utp.homesecure.user.application.commands;

// tiene los datos para cambiar el estado del usuario
public record SetUserActiveCommand(Long userId, boolean active) {}
