package com.daino.app.domain.schedule;

import java.time.LocalDateTime;

public record ScheduleWarning(long id, String type, String message, String rawValue,
                              boolean resolved, Long resolvedBy, LocalDateTime resolvedAt) {

  public ScheduleWarning resolve(long actorId, LocalDateTime resolvedAt) {
    return new ScheduleWarning(id, type, message, rawValue, true, actorId, resolvedAt);
  }
}
