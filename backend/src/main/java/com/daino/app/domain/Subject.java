package com.daino.app.domain;

public record Subject(
        long id,
        String name,
        String code,
        String career,
        int term,
        int credits,
        String description) {
}
