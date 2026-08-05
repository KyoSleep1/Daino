package com.daino.app.schedule.domain.aggregate;

import com.daino.app.shared.domain.DomainValidationException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

public final class ScheduleSlot {

  private final long id;
  private final DayOfWeek day;
  private final LocalTime startTime;
  private final LocalTime endTime;
  private final String subjectCode;
  private final String subjectName;
  private final String teacher;
  private final String room;
  private final Long courseOfferingId;
  private final Double matchConfidence;
  private final boolean needsReview;

  public ScheduleSlot(long id, DayOfWeek day, LocalTime startTime, LocalTime endTime,
      String subjectCode, String subjectName, String teacher, String room,
      Long courseOfferingId, Double matchConfidence, boolean needsReview) {
    if (id <= 0 || day == null || startTime == null || endTime == null
        || !endTime.isAfter(startTime)) {
      throw new DomainValidationException("El bloque del horario no es válido.");
    }
    this.id = id;
    this.day = day;
    this.startTime = startTime;
    this.endTime = endTime;
    this.subjectCode = clean(subjectCode);
    this.subjectName = required(subjectName, "La materia del bloque es obligatoria.");
    this.teacher = clean(teacher);
    this.room = clean(room);
    this.courseOfferingId = courseOfferingId;
    this.matchConfidence = matchConfidence;
    this.needsReview = needsReview;
  }

  public ScheduleSlot assignOffering(long offeringId, String newRoom) {
    if (offeringId <= 0) {
      throw new DomainValidationException("Selecciona una asignación académica válida.");
    }
    String assignedRoom = newRoom == null || newRoom.isBlank() ? room : newRoom.strip();
    return new ScheduleSlot(id, day, startTime, endTime, subjectCode, subjectName, teacher,
        assignedRoom, offeringId, 100.0, false);
  }

  private static String required(String value, String message) {
    String clean = clean(value);
    if (clean.isBlank()) {
      throw new DomainValidationException(message);
    }
    return clean;
  }

  private static String clean(String value) {
    return value == null ? "" : value.strip();
  }

  public long id() {
    return id;
  }

  public DayOfWeek day() {
    return day;
  }

  public String dayLabel() {
    String label = day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-MX"));
    return Character.toUpperCase(label.charAt(0)) + label.substring(1);
  }

  public LocalTime startTime() {
    return startTime;
  }

  public LocalTime endTime() {
    return endTime;
  }

  public String subjectCode() {
    return subjectCode;
  }

  public String subjectName() {
    return subjectName;
  }

  public String teacher() {
    return teacher;
  }

  public String room() {
    return room;
  }

  public Long courseOfferingId() {
    return courseOfferingId;
  }

  public Double matchConfidence() {
    return matchConfidence;
  }

  public boolean needsReview() {
    return needsReview;
  }
}
