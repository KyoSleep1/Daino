package com.daino.app.model;

public class User {
    private long id;
    private String name;
    private String email;
    private String password;
    private Role role;
    private String studentNumber;
    private String career;
    private Integer term;
    private String academy;
    private boolean active;

    public User() {
    }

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

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public void setStudentNumber(String studentNumber) {
        this.studentNumber = studentNumber;
    }

    public String getCareer() {
        return career;
    }

    public void setCareer(String career) {
        this.career = career;
    }

    public Integer getTerm() {
        return term;
    }

    public void setTerm(Integer term) {
        this.term = term;
    }

    public String getAcademy() {
        return academy;
    }

    public void setAcademy(String academy) {
        this.academy = academy;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
