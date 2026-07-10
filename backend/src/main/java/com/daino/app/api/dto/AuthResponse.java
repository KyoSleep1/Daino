package com.daino.app.api.dto;

import com.daino.app.domain.Role;
import com.daino.app.domain.User;

public record AuthResponse(UserDto user, Role role, String accessToken) {

    public static AuthResponse from(User user, String accessToken) {
        return new AuthResponse(UserDto.from(user), user.role(), accessToken);
    }
}
