package com.daino.app.user.domain;

import com.daino.app.shared.domain.DomainValidationException;

public record Teacher(long userId, FullName name, InstitutionalEmail email, String academicArea,
                      String biography, String contact, boolean active) {

  public Teacher(long userId, FullName name, InstitutionalEmail email, String academicArea,
      String biography, String contact, boolean active) {
    if (userId <= 0) {
      throw new DomainValidationException("El profesor debe tener un identificador válido.");
    }
    this.userId = userId;
    this.name = name;
    this.email = email;
    this.academicArea = text(academicArea, "El área académica es obligatoria.", 80);
    this.biography = optionalText(biography, "La biografía no puede exceder 500 caracteres.", 500);
    this.contact = optionalText(contact, "El contacto no puede exceder 80 caracteres.", 80);
    this.active = active;
  }

  private static String text(String value, String message, int maxLength) {
    if (value == null || value.isBlank()) {
      throw new DomainValidationException(message);
    }
    return optionalText(value, message, maxLength);
  }

  private static String optionalText(String value, String message, int maxLength) {
    String clean = value == null ? "" : value.strip();
    if (clean.length() > maxLength) {
      throw new DomainValidationException(message);
    }
    return clean;
  }

  public Teacher updateProfile(FullName newName, String newAcademicArea, String newBiography,
      String newContact) {
    return new Teacher(userId, newName, email, newAcademicArea, newBiography, newContact, active);
  }
}
