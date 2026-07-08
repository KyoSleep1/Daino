package com.daino.app.domain;

import com.daino.app.common.ApiException;

public enum Role {
    alumno,
    profesor,
    admin;

    public static Role parse(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("El rol es obligatorio.");
        }
        try {
            return Role.valueOf(value.trim().toLowerCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("El rol debe ser alumno, profesor o admin.");
        }
    }
}
