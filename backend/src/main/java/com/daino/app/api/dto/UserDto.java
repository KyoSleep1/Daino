package com.daino.app.api.dto;

import com.daino.app.domain.Role;
import com.daino.app.domain.User;

public record UserDto(
        long id,
        String name,
        String email,
        Role role,
        String studentNumber,
        String career,
        Integer term,
        String academy,
        boolean active) {

    public static UserDto from(User user) {
        return new UserDto(user.id(), user.name(), user.email(), user.role(), user.studentNumber(), user.career(),
                user.term(), user.academy(), user.active());
    }
}
