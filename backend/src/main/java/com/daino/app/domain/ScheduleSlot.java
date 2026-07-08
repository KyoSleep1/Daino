package com.daino.app.domain;

public record ScheduleSlot(
        String day,
        String startTime,
        String endTime,
        String subjectCode,
        String subjectName,
        String teacher,
        String room) {

    public ScheduleSlot {
        day = day == null ? "" : day.trim();
        startTime = startTime == null ? "" : startTime.trim();
        endTime = endTime == null ? "" : endTime.trim();
        subjectCode = subjectCode == null ? "" : subjectCode.trim();
        subjectName = subjectName == null ? "" : subjectName.trim();
        teacher = teacher == null ? "" : teacher.trim();
        room = room == null ? "" : room.trim();
    }
}
