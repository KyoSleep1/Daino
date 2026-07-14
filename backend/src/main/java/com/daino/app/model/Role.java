package com.daino.app.model;

import com.daino.app.controller.exception.ApiException;

public enum Role {
    student,
    teacher,
    admin;

    public static Role parse(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("El rol es obligatorio.");
        }
        try {
            return Role.valueOf(value.trim().toLowerCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("El rol debe ser student, teacher o admin.");
        }
    }
}
