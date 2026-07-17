package com.daino.app.schedule.domain;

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
