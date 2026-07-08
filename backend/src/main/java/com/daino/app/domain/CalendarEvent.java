package com.daino.app.domain;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record CalendarEvent(
        long id,
        EventType type,
        String title,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime time,
        String creator,
        Long groupId,
        Long subjectId,
        Long teacherId,
        String room) {
}
