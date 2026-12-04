package com.utp.homesecure.user.interfaces.rest.resources;

import com.utp.homesecure.user.domain.enums.Role;

public record UpdateUserRequest(String firstName, String lastName, String email,
                                String password, Role role, String phone) {}
