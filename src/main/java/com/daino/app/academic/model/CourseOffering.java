package com.daino.app.academic.model;

public class CourseOffering {

  private final long id;
  private final long facultyId;
  private final String faculty;
  private final long groupId;
  private final String group;
  private final long periodId;
  private final String period;
  private final long subjectId;
  private final String subject;
  private final String subjectCode;
  private final long teacherId;
  private final String teacher;
  private final boolean active;
  private final int students;

  public CourseOffering(long id, long facultyId, String faculty, long groupId, String group,
      long periodId,
      String period, long subjectId, String subject, String subjectCode, long teacherId,
      String teacher,
      boolean active, int students) {
    this.id = id;
    this.facultyId = facultyId;
    this.faculty = faculty;
    this.groupId = groupId;
    this.group = group;
    this.periodId = periodId;
    this.period = period;
    this.subjectId = subjectId;
    this.subject = subject;
    this.subjectCode = subjectCode;
    this.teacherId = teacherId;
    this.teacher = teacher;
    this.active = active;
    this.students = students;
  }

  public long getId() {
    return id;
  }

  public long getFacultyId() {
    return facultyId;
  }

  public String getFaculty() {
    return faculty;
  }

  public long getGroupId() {
    return groupId;
  }

  public String getGroup() {
    return group;
  }

  public long getPeriodId() {
    return periodId;
  }

  public String getPeriod() {
    return period;
  }

  public long getSubjectId() {
    return subjectId;
  }

  public String getSubject() {
    return subject;
  }

  public String getSubjectCode() {
    return subjectCode;
  }

  public long getTeacherId() {
    return teacherId;
  }

  public String getTeacher() {
    return teacher;
  }

  public boolean isActive() {
    return active;
  }

  public int getStudents() {
    return students;
  }
}
