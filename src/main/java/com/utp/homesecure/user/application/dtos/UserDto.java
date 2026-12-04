package com.utp.homesecure.user.application.dtos;

import com.utp.homesecure.user.domain.enums.Role;
import com.utp.homesecure.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Set;

// tiene los datos del usuario para transferirlos a otra clase (nunca incluye la contraseña)
public record UserDto(Long id, String accountId, String firstName, String lastName,
                      String email, String phone, Role role, UserStatus status, Instant createdAt,
                      boolean founder, Set<Long> authorizedCameraIds) {}
