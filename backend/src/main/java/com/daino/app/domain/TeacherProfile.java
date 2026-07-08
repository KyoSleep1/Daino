package com.daino.app.domain;

import java.util.List;

public record TeacherProfile(
        long id,
        String name,
        String email,
        String academy,
        List<String> careers,
        List<String> subjects,
        String bio,
        String phone,
        boolean active) {

    public TeacherProfile {
        careers = careers == null ? List.of() : List.copyOf(careers);
        subjects = subjects == null ? List.of() : List.copyOf(subjects);
        bio = bio == null ? "" : bio;
        phone = phone == null ? "" : phone;
    }
}
