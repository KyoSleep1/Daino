package com.daino.app.schedule.model;

import java.time.LocalDateTime;

public class ScheduleWarning {

  private final long id;
  private final String type;
  private final String message;
  private final String rawValue;
  private final boolean resolved;
  private final Long resolvedBy;
  private final LocalDateTime resolvedAt;

  public ScheduleWarning(long id, String type, String message, String rawValue, boolean resolved,
      Long resolvedBy, LocalDateTime resolvedAt) {
    this.id = id;
    this.type = type;
    this.message = message;
    this.rawValue = rawValue;
    this.resolved = resolved;
    this.resolvedBy = resolvedBy;
    this.resolvedAt = resolvedAt;
  }

  public long getId() {
    return id;
  }

  public String getType() {
    return type;
  }

  public String getMessage() {
    return message;
  }

  public String getRawValue() {
    return rawValue;
  }

  public boolean isResolved() {
    return resolved;
  }

  public Long getResolvedBy() {
    return resolvedBy;
  }

  public LocalDateTime getResolvedAt() {
    return resolvedAt;
  }
}
