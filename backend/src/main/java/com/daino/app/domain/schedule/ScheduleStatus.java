package com.daino.app.domain.schedule;

public enum ScheduleStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    public static ScheduleStatus fromPersistence(String value) {
        return valueOf(value.toUpperCase());
    }

    public String persistenceValue() {
        return name().toLowerCase();
    }
}
