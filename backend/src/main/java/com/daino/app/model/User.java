package com.daino.app.model;

public class User {
    private final long id;
    private final String name;
    private final String email;
    private final String password;
    private final Role role;
    private final String studentNumber;
    private final String career;
    private final Integer term;
    private final String academy;
    private final boolean active;

    public User(long id, String name, String email, String password, Role role, String studentNumber, String career,
            Integer term, String academy, boolean active) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.studentNumber = studentNumber;
        this.career = career;
        this.term = term;
        this.academy = academy;
        this.active = active;
    }

    public User withAcademicData(String newCareer, Integer newTerm) {
        return new User(id, name, email, password, role, studentNumber, newCareer, newTerm, academy, active);
    }

    public User withPassword(String newPassword) {
        return new User(id, name, email, newPassword, role, studentNumber, career, term, academy, active);
    }

    public User withActive(boolean active) {
        return new User(id, name, email, password, role, studentNumber, career, term, academy, active);
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public String getCareer() {
        return career;
    }

    public Integer getTerm() {
        return term;
    }

    public String getAcademy() {
        return academy;
    }

    public boolean isActive() {
        return active;
    }

}
