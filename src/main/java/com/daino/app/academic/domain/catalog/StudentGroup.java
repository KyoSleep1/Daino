package com.daino.app.academic.domain.catalog;

import com.daino.app.shared.domain.DomainValidationException;

public final class StudentGroup {

  private final long id;
  private final long facultyId;
  private final String group;
  private final int section;
  private final int term;
  private final boolean active;

  private StudentGroup(long id, long facultyId, String group, int section, int term,
      boolean active) {
    if (id <= 0 || facultyId <= 0) {
      throw new DomainValidationException("El grupo debe tener identificadores validos.");
    }
    if (group == null || group.isBlank() || section < 1 || section > 5 || term < 1 || term > 9) {
      throw new DomainValidationException("El grupo academico no es valido.");
    }
    this.id = id;
    this.facultyId = facultyId;
    this.group = group.strip();
    this.section = section;
    this.term = term;
    this.active = active;
  }

  public static StudentGroup restore(long id, long facultyId, String group, int section, int term,
      boolean active) {
    return new StudentGroup(id, facultyId, group, section, term, active);
  }

  public boolean belongsTo(long expectedFacultyId) {
    return facultyId == expectedFacultyId;
  }

  public boolean hasCoordinates(int expectedTerm, int expectedSection) {
    return term == expectedTerm && section == expectedSection;
  }

  public long id() {
    return id;
  }

  public long facultyId() {
    return facultyId;
  }

  public String group() {
    return group;
  }

  public int section() {
    return section;
  }

  public int term() {
    return term;
  }

  public boolean active() {
    return active;
  }
}
