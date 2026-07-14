package com.daino.app.model;

import java.time.LocalDateTime;

public class ScheduleWarning {
    private long id;
    private String type;
    private String message;
    private String rawValue;
    private boolean resolved;
    private Long resolvedBy;
    private LocalDateTime resolvedAt;

    public ScheduleWarning() {
    }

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

    public void setId(long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRawValue() {
        return rawValue;
    }

    public void setRawValue(String rawValue) {
        this.rawValue = rawValue;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public Long getResolvedBy() {
        return resolvedBy;
    }

    public void setResolvedBy(Long resolvedBy) {
        this.resolvedBy = resolvedBy;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
