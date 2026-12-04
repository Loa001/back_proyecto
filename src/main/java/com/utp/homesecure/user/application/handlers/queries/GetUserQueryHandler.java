package com.utp.homesecure.user.application.handlers.queries;

import com.utp.homesecure.user.application.assemblers.UserDtoAssembler;
import com.utp.homesecure.user.application.dtos.UserDto;
import com.utp.homesecure.user.application.failure.UserFailure;
import com.utp.homesecure.user.application.failure.UserFailureException;
import com.utp.homesecure.user.application.queries.GetUserQuery;
import com.utp.homesecure.user.domain.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
// busca los datos de un usuario
@Transactional(readOnly = true)
public class GetUserQueryHandler {
    private final UserRepository users;

    public GetUserQueryHandler(UserRepository users) { this.users = users; }

    public UserDto handle(GetUserQuery query) {
        return UserDtoAssembler.toDto(users.findById(query.id())
                .filter(u -> u.getHomeAccountId().equals(query.homeAccountId()))
                .orElseThrow(() -> new UserFailureException(new UserFailure.UserNotFound())));
    }
}
