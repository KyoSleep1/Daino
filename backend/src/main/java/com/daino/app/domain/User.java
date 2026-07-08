package com.daino.app.domain;

public record User(
        long id,
        String name,
        String email,
        String password,
        Role role,
        String studentNumber,
        String career,
        Integer term,
        String academy,
        boolean active) {

    public User withAcademicData(String newCareer, Integer newTerm) {
        return new User(id, name, email, password, role, studentNumber, newCareer, newTerm, academy, active);
    }

    public User withPassword(String newPassword) {
        return new User(id, name, email, newPassword, role, studentNumber, career, term, academy, active);
    }

    public User withActive(boolean active) {
        return new User(id, name, email, password, role, studentNumber, career, term, academy, active);
    }
}
