package com.daino.app.academic.model;

public class Enrollment {

  private final long studentId;
  private final long groupId;
  private final long facultyId;
  private final String career;
  private final String group;
  private final int term;

  public Enrollment(long studentId, long groupId, long facultyId, String career, String group,
      int term) {
    this.studentId = studentId;
    this.groupId = groupId;
    this.facultyId = facultyId;
    this.career = career;
    this.group = group;
    this.term = term;
  }

  public long getStudentId() {
    return studentId;
  }

  public long getGroupId() {
    return groupId;
  }

  public long getFacultyId() {
    return facultyId;
  }

  public String getCareer() {
    return career;
  }

  public String getGroup() {
    return group;
  }

  public int getTerm() {
    return term;
  }
}
