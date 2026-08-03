package com.daino.app.academic.domain.subject;

import com.daino.app.shared.domain.DomainValidationException;
import java.util.Locale;

public record SubjectCode(String value) {

  public SubjectCode {
    if (value == null || value.isBlank()) {
      throw new DomainValidationException("El código de la materia es obligatorio.");
    }
    value = value.strip().toUpperCase(Locale.ROOT);
    if (value.length() > 50 || !value.matches("[A-Z0-9._-]+")) {
      throw new DomainValidationException(
          "El código de la materia solo puede contener letras, números, puntos, guiones y guiones bajos.");
    }
  }

  public static SubjectCode of(String value) {
    return new SubjectCode(value);
  }

  @Override
  public String toString() {
    return value;
  }
}
