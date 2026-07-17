package com.daino.app.schedule.domain.aggregate;

import com.daino.app.shared.domain.DomainValidationException;
import java.time.LocalDateTime;

public final class ScheduleWarning {

  private final long id;
  private final String type;
  private final String message;
  private final String rawValue;
  private final boolean resolved;
  private final Long resolvedBy;
  private final LocalDateTime resolvedAt;

  public ScheduleWarning(long id, String type, String message, String rawValue,
      boolean resolved, Long resolvedBy, LocalDateTime resolvedAt) {
    if (id <= 0 || type == null || type.isBlank() || message == null || message.isBlank()) {
      throw new DomainValidationException("La advertencia del horario no es válida.");
    }
    this.id = id;
    this.type = type.strip();
    this.message = message.strip();
    this.rawValue = rawValue;
    this.resolved = resolved;
    this.resolvedBy = resolvedBy;
    this.resolvedAt = resolvedAt;
  }

  public ScheduleWarning resolve(long actorId, LocalDateTime time) {
    if (actorId <= 0 || time == null) {
      throw new DomainValidationException("La resolución de la advertencia no es válida.");
    }
    return new ScheduleWarning(id, type, message, rawValue, true, actorId, time);
  }

  public long id() {
    return id;
  }

  public String type() {
    return type;
  }

  public String message() {
    return message;
  }

  public String rawValue() {
    return rawValue;
  }

  public boolean resolved() {
    return resolved;
  }

  public Long resolvedBy() {
    return resolvedBy;
  }

  public LocalDateTime resolvedAt() {
    return resolvedAt;
  }
}
