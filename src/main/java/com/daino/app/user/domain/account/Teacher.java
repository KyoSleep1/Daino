package com.daino.app.user.domain.account;

import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;

public final class Teacher extends UserAccount {

  private final String academicArea;
  private final String biography;
  private final String contact;

  public Teacher(long id, FullName name, InstitutionalEmail email, String passwordHash,
      String academicArea, String biography, String contact, boolean active) {
    super(id, name, email, passwordHash, active);
    this.academicArea = required(academicArea, "El área académica es obligatoria.", 80);
    this.biography = optional(biography, "La biografía no puede exceder 500 caracteres.", 500);
    this.contact = optional(contact, "El contacto no puede exceder 80 caracteres.", 80);
  }

  public Teacher(long id, FullName name, InstitutionalEmail email, String academicArea,
      String biography, String contact, boolean active) {
    this(id, name, email, "", academicArea, biography, contact, active);
  }

  @Override
  public UserRole role() {
    return UserRole.TEACHER;
  }

  public Teacher updateProfile(FullName newName, String newAcademicArea, String newBiography,
      String newContact) {
    return new Teacher(id(), newName, email(), passwordHash(), newAcademicArea, newBiography,
        newContact, active());
  }

  @Override
  protected Teacher withActive(boolean active) {
    return new Teacher(id(), name(), email(), passwordHash(), academicArea, biography, contact,
        active);
  }

  private static String required(String value, String message, int maxLength) {
    if (value == null || value.isBlank()) {
      throw new DomainValidationException(message);
    }
    return optional(value, message, maxLength);
  }

  private static String optional(String value, String message, int maxLength) {
    String clean = value == null ? "" : value.strip();
    if (clean.length() > maxLength) {
      throw new DomainValidationException(message);
    }
    return clean;
  }

  public long userId() {
    return id();
  }

  public String academicArea() {
    return academicArea;
  }

  public String biography() {
    return biography;
  }

  public String contact() {
    return contact;
  }
}
