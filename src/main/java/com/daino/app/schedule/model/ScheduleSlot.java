package com.daino.app.schedule.model;

public class ScheduleSlot {

  private final long id;
  private final String day;
  private final String startTime;
  private final String endTime;
  private final String subjectCode;
  private final String subjectName;
  private final String teacher;
  private final String room;
  private final Long courseOfferingId;
  private final Double matchConfidence;
  private final boolean needsReview;

  public ScheduleSlot(String day, String startTime, String endTime, String subjectCode,
      String subjectName,
      String teacher, String room) {
    this(0L, day, startTime, endTime, subjectCode, subjectName, teacher, room, null, null, true);
  }

  public ScheduleSlot(long id, String day, String startTime, String endTime, String subjectCode,
      String subjectName, String teacher, String room, Long courseOfferingId,
      Double matchConfidence,
      boolean needsReview) {
    this.id = id;
    this.day = normalize(day);
    this.startTime = normalize(startTime);
    this.endTime = normalize(endTime);
    this.subjectCode = normalize(subjectCode);
    this.subjectName = normalize(subjectName);
    this.teacher = normalize(teacher);
    this.room = normalize(room);
    this.courseOfferingId = courseOfferingId;
    this.matchConfidence = matchConfidence;
    this.needsReview = needsReview;
  }

  public long getId() {
    return id;
  }

  public String getDay() {
    return day;
  }

  public String getStartTime() {
    return startTime;
  }

  public String getEndTime() {
    return endTime;
  }

  public String getSubjectCode() {
    return subjectCode;
  }

  public String getSubjectName() {
    return subjectName;
  }

  public String getTeacher() {
    return teacher;
  }

  public String getRoom() {
    return room;
  }

  public Long getCourseOfferingId() {
    return courseOfferingId;
  }

  public Double getMatchConfidence() {
    return matchConfidence;
  }

  public boolean isNeedsReview() {
    return needsReview;
  }

  private String normalize(String value) {
    return value == null ? "" : value.trim();
  }
}
