package com.daino.app.domain.user;

public enum UserRole {
    STUDENT,
    TEACHER,
    ADMIN;

    public static UserRole fromPersistence(String value) {
        return valueOf(value.toUpperCase());
    }

    public String persistenceValue() {
        return name().toLowerCase();
    }
}
