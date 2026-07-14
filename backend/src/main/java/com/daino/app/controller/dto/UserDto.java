package com.daino.app.controller.dto;

import com.daino.app.model.Role;
import com.daino.app.model.User;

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
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getStudentNumber(), user.getCareer(),
                user.getTerm(), user.getAcademy(), user.isActive());
    }
}
