package com.daino.app.domain;

public record StudentGroup(
        long id,
        long facultyId,
        String group,
        int section,
        int term,
        boolean active) {
}
