package com.utp.homesecure.user.application.failure;

// define los errores personalizados  de usuarios
public sealed interface UserFailure permits UserFailure.DuplicateEmail,
        UserFailure.UserNotFound, UserFailure.InvalidUserData {

    // el correo electrónico ya está registrado
    record DuplicateEmail() implements UserFailure {}

    // no se encontró el usuario solicitado
    record UserNotFound() implements UserFailure {}

    // los datos enviados para el usuario no son válidos
    record InvalidUserData(String detail) implements UserFailure {}
}
