package com.daino.app.controller.dto;

import com.daino.app.model.Role;
import com.daino.app.model.User;

public record AuthResponse(UserDto user, Role role, String accessToken) {

    public static AuthResponse from(User user, String accessToken) {
        return new AuthResponse(UserDto.from(user), user.getRole(), accessToken);
    }
}
