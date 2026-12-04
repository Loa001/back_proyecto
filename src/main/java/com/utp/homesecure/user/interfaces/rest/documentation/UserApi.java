package com.utp.homesecure.user.interfaces.rest.documentation;

import com.utp.homesecure.user.application.dtos.UserDto;
import com.utp.homesecure.user.interfaces.rest.resources.CreateUserRequest;
import com.utp.homesecure.user.interfaces.rest.resources.SetCameraAccessRequest;
import com.utp.homesecure.user.interfaces.rest.resources.SetUserActiveRequest;
import com.utp.homesecure.user.interfaces.rest.resources.UpdateUserRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;

//sirve para ver todo lo que va a mostarra el swgger//
@Tag(name = "Users", description = "Operaciones de gestión de usuarios de HomeSecure")
public interface UserApi {
    @Operation(summary = "Agregar integrante al hogar (solo administrador)")
    ResponseEntity<UserDto> create(CreateUserRequest request);

    @Operation(summary = "Listar los usuarios del hogar")
    List<UserDto> list();

    @Operation(summary = "Buscar usuario por ID")
    UserDto get(Long id);

    @Operation(summary = "Editar usuario")
    UserDto update(Long id, UpdateUserRequest request);

    @Operation(summary = "Activar o desactivar usuario")
    UserDto setActive(Long id, SetUserActiveRequest request);

    @Operation(summary = "Definir las cámaras visibles para un invitado")
    UserDto setCameras(Long id, SetCameraAccessRequest request);

    @Operation(summary = "Eliminar usuario")
    ResponseEntity<Void> delete(Long id);
}
