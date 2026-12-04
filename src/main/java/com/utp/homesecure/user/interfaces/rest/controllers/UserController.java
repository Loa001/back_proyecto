package com.utp.homesecure.user.interfaces.rest.controllers;

import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.user.application.dtos.UserDto;
import com.utp.homesecure.user.application.handlers.commands.UserCommandHandler;
import com.utp.homesecure.user.application.handlers.queries.GetUserQueryHandler;
import com.utp.homesecure.user.application.handlers.queries.ListUsersQueryHandler;
import com.utp.homesecure.user.application.queries.GetUserQuery;
import com.utp.homesecure.user.application.queries.ListUsersQuery;
import com.utp.homesecure.user.interfaces.rest.documentation.UserApi;
import com.utp.homesecure.user.interfaces.rest.mappers.UserRestMapper;
import com.utp.homesecure.user.interfaces.rest.resources.CreateUserRequest;
import com.utp.homesecure.user.interfaces.rest.resources.SetCameraAccessRequest;
import com.utp.homesecure.user.interfaces.rest.resources.SetUserActiveRequest;
import com.utp.homesecure.user.interfaces.rest.resources.UpdateUserRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

//se encarga de reciba las solicitudes http y devuelva las respuestas en formato JSON
@RestController
@RequestMapping("/api/v1/users")
public class UserController implements UserApi {
    private final UserCommandHandler commands;
    private final GetUserQueryHandler getUser;
    private final ListUsersQueryHandler listUsers;
    private final CurrentUser current;

    public UserController(UserCommandHandler commands, GetUserQueryHandler getUser,
                          ListUsersQueryHandler listUsers, CurrentUser current) {
        this.commands = commands;
        this.getUser = getUser;
        this.listUsers = listUsers;
        this.current = current;
    }

    @Override
    @PostMapping
    public ResponseEntity<UserDto> create(@RequestBody CreateUserRequest request) {
        String home = current.requireUserManager().getHomeAccountId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commands.addMember(home, UserRestMapper.toCommand(request)));
    }

    @Override
    @GetMapping
    public List<UserDto> list() {
        return listUsers.handle(new ListUsersQuery(current.requireUserManager().getHomeAccountId()));
    }

    @Override
    @GetMapping("/{id}")
    public UserDto get(@PathVariable Long id) {
        return getUser.handle(new GetUserQuery(current.requireUserManager().getHomeAccountId(), id));
    }

    @Override
    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @RequestBody UpdateUserRequest request) {
        String home = current.requireUserManager().getHomeAccountId();
        return commands.update(home, UserRestMapper.toCommand(id, request));
    }

    @Override
    @PatchMapping("/{id}/active")
    public UserDto setActive(@PathVariable Long id, @RequestBody SetUserActiveRequest request) {
        String home = current.requireUserManager().getHomeAccountId();
        return commands.setActive(home, UserRestMapper.toCommand(id, request));
    }

    @Override
    @PutMapping("/{id}/cameras")
    public UserDto setCameras(@PathVariable Long id, @RequestBody SetCameraAccessRequest request) {
        return commands.setCameras(current.requireUserManager().getHomeAccountId(), id, request.cameraIds());
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        commands.delete(current.requireUserManager().getHomeAccountId(), id);
        return ResponseEntity.noContent().build();
    }
}
