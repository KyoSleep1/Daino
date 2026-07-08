package com.daino.app.domain;

public record Enrollment(
        long studentId,
        long subjectId,
        Long groupId,
        String career) {
}
