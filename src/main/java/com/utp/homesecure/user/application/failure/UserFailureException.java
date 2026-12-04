package com.utp.homesecure.user.application.failure;

// maneja los errores del usuario.
public class UserFailureException extends RuntimeException {
    private final UserFailure failure;

    // recibe el error ocurrido
    public UserFailureException(UserFailure failure) {
        super(messageFor(failure));
        this.failure = failure;
    }

    public UserFailure getFailure() {
        return failure;
    }

    // devuelve el mensaje del error
    private static String messageFor(UserFailure failure) {
        if (failure instanceof UserFailure.DuplicateEmail) {
            return "Ya existe un usuario con ese correo";
        }
        if (failure instanceof UserFailure.UserNotFound) {
            return "Usuario no encontrado";
        }
        if (failure instanceof UserFailure.InvalidUserData invalid) {
            return invalid.detail();
        }
        return "Ocurrió un error al procesar el usuario";
    }
}
