package com.daino.app.user.domain.account;

public enum UserRole {
  STUDENT,
  TEACHER,
  ADMIN;

  public static UserRole fromPersistence(String value) {
    return valueOf(value.toUpperCase());
  }

  public String persistenceValue() {
    return name();
  }

  public String label() {
    return switch (this) {
      case STUDENT -> "Alumno";
      case TEACHER -> "Profesor";
      case ADMIN -> "Administrador";
    };
  }
}
