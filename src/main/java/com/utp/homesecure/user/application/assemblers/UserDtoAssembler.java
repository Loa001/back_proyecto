package com.utp.homesecure.user.application.assemblers;

import com.utp.homesecure.user.application.dtos.UserDto;
import com.utp.homesecure.user.domain.aggregates.User;

import java.util.Set;

// convierte User en Userdto
public final class UserDtoAssembler {
    private UserDtoAssembler() {}

    // pasa los datos del usuario al dto.
    public static UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getAccountId().userAccountId(),
                user.getFirstName(), user.getLastName(), user.getEmail().value(), user.getPhone(),
                user.getRole(), user.getStatus(), user.getCreatedAt(), user.isHomeFounder(),
                Set.copyOf(user.getAuthorizedCameraIds()));
    }
}
