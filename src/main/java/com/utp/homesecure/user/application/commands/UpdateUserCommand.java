package com.utp.homesecure.user.application.commands;

import com.utp.homesecure.user.domain.enums.Role;

// tiene los datos para editar un usuario; password y role son opcionales
public record UpdateUserCommand(Long userId, String firstName, String lastName, String email,
                                String password, Role role, String phone) {}
