package com.daino.app.domain;

import java.time.LocalDateTime;

public record ScheduleWarning(long id, String type, String message, String rawValue, boolean resolved,
        Long resolvedBy, LocalDateTime resolvedAt) {
}
