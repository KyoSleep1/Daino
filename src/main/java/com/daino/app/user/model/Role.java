package com.daino.app.user.model;

import com.daino.app.shared.web.ApiException;

public enum Role {
  STUDENT,
  TEACHER,
  ADMIN;

  public static Role parse(String value) {
    if (value == null || value.isBlank()) {
      throw ApiException.badRequest("El rol es obligatorio.");
    }
    try {
      return Role.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      throw ApiException.badRequest("El rol debe ser STUDENT, TEACHER o ADMIN.");
    }
  }
}
