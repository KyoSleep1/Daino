package com.daino.app.user.domain.account;

import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.identity.StudentNumber;

public final class Student extends UserAccount {

  private final StudentNumber studentNumber;
  private final String facultyName;
  private final int term;

  public Student(long id, FullName name, InstitutionalEmail email, String passwordHash,
      StudentNumber studentNumber, String facultyName, Integer term, boolean active) {
    super(id, name, email, passwordHash, active);
    if (studentNumber == null || facultyName == null || facultyName.isBlank() || term == null
        || term < 1 || term > 9) {
      throw new DomainValidationException("El perfil de alumno no es válido.");
    }
    this.studentNumber = studentNumber;
    this.facultyName = facultyName.strip();
    this.term = term;
  }

  @Override
  public UserRole role() {
    return UserRole.STUDENT;
  }

  @Override
  protected Student withActive(boolean active) {
    return new Student(id(), name(), email(), passwordHash(), studentNumber, facultyName, term,
        active);
  }

  public StudentNumber studentNumber() {
    return studentNumber;
  }

  public String facultyName() {
    return facultyName;
  }

  public int term() {
    return term;
  }
}
