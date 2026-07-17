package com.daino.app.academic.model;

public class StudentGroup {

  private final long id;
  private final long facultyId;
  private final String group;
  private final int section;
  private final int term;
  private final boolean active;

  public StudentGroup(long id, long facultyId, String group, int section, int term,
      boolean active) {
    this.id = id;
    this.facultyId = facultyId;
    this.group = group;
    this.section = section;
    this.term = term;
    this.active = active;
  }

  public long getId() {
    return id;
  }

  public long getFacultyId() {
    return facultyId;
  }

  public String getGroup() {
    return group;
  }

  public int getSection() {
    return section;
  }

  public int getTerm() {
    return term;
  }

  public boolean isActive() {
    return active;
  }
}
