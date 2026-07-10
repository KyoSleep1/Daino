package com.daino.app.domain;

public record Enrollment(
        long studentId,
        long groupId,
        long facultyId,
        String career,
        String group,
        int term) {
}
