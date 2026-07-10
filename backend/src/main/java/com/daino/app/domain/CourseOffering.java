package com.daino.app.domain;

public record CourseOffering(
        long id,
        long facultyId,
        String faculty,
        long groupId,
        String group,
        long periodId,
        String period,
        long subjectId,
        String subject,
        String subjectCode,
        long teacherId,
        String teacher,
        boolean active,
        int students) {
}
