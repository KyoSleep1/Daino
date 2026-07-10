package com.daino.app.domain;

public record ScheduleSlot(
        long id,
        String day,
        String startTime,
        String endTime,
        String subjectCode,
        String subjectName,
        String teacher,
        String room,
        Long courseOfferingId,
        Double matchConfidence,
        boolean needsReview) {

    public ScheduleSlot(String day, String startTime, String endTime, String subjectCode, String subjectName,
            String teacher, String room) {
        this(0L, day, startTime, endTime, subjectCode, subjectName, teacher, room, null, null, true);
    }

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
