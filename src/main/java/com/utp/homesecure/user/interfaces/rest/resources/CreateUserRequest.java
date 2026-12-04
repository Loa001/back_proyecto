package com.utp.homesecure.user.interfaces.rest.resources;

import com.utp.homesecure.user.domain.enums.Role;

//definir datos de la api
//Recibe los datos necesarios para crear un usuario. La contraseña se cifra en el servidor.
public record CreateUserRequest(String firstName, String lastName, String email,
                                String password, Role role, String phone) {}
