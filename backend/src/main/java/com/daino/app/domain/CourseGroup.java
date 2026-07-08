package com.daino.app.domain;

public record CourseGroup(
        long id,
        long subjectId,
        Long teacherId,
        String group,
        int students) {

    public CourseGroup withStudentDelta(int delta) {
        return new CourseGroup(id, subjectId, teacherId, group, Math.max(0, students + delta));
    }
}
