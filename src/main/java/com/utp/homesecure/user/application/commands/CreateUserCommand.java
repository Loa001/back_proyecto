package com.utp.homesecure.user.application.commands;

import com.utp.homesecure.user.domain.enums.Role;

//tiene los datos necesarios para crear un usuario
public record CreateUserCommand(String firstName, String lastName, String email,
                                String password, Role role, String phone) {}
