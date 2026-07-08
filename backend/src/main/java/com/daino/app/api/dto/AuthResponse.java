package com.daino.app.api.dto;

import com.daino.app.domain.Role;
import com.daino.app.domain.User;

public record AuthResponse(UserDto user, Role role) {

    public static AuthResponse from(User user) {
        return new AuthResponse(UserDto.from(user), user.role());
    }
}
