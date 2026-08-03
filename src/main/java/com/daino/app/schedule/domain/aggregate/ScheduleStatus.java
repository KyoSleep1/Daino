package com.daino.app.schedule.domain.aggregate;

public enum ScheduleStatus {
  DRAFT,
  PUBLISHED,
  ARCHIVED;

  public static ScheduleStatus fromPersistence(String value) {
    return valueOf(value.toUpperCase());
  }

  public String persistenceValue() {
    return name();
  }
}
