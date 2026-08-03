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
}
