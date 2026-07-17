package com.daino.app.domain.user;

import com.daino.app.domain.DomainValidationException;

public final class PasswordPolicy {
    private PasswordPolicy() {
    }

    public static String validate(String value) {
        if (value == null || !value.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$")) {
            throw new DomainValidationException(
                    "La contraseña debe tener mínimo 8 caracteres, mayúsculas, minúsculas y un número.");
        }
        return value;
    }
}
