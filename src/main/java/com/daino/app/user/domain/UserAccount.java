package com.daino.app.user.domain;

public record UserAccount(long id, FullName name, InstitutionalEmail email, String passwordHash,
                          UserRole role, StudentNumber studentNumber, String facultyName,
                          Integer term, String academicArea, boolean active) {

  public UserAccount activate() {
    return copy(true);
  }

  public UserAccount deactivate() {
    return copy(false);
  }

  private UserAccount copy(boolean newActive) {
    return new UserAccount(id, name, email, passwordHash, role, studentNumber,
        facultyName, term, academicArea, newActive);
  }
}
