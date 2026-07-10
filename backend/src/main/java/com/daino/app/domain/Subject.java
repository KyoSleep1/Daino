package com.daino.app.domain;

public record Subject(
        long id,
        String name,
        String code,
        int credits,
        String description,
        boolean active) {
}
