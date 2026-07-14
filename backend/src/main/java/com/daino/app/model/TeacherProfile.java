package com.daino.app.model;

import java.util.List;

public class TeacherProfile {
    private long id;
    private String name;
    private String email;
    private String academy;
    private List<String> careers;
    private List<String> subjects;
    private String bio;
    private String phone;
    private boolean active;

    public TeacherProfile() {
        this.careers = List.of();
        this.subjects = List.of();
        this.bio = "";
        this.phone = "";
    }

    public TeacherProfile(long id, String name, String email, String academy, List<String> careers,
            List<String> subjects, String bio, String phone, boolean active) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.academy = academy;
        setCareers(careers);
        setSubjects(subjects);
        setBio(bio);
        setPhone(phone);
        this.active = active;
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

    public String getAcademy() {
        return academy;
    }

    public void setAcademy(String academy) {
        this.academy = academy;
    }

    public List<String> getCareers() {
        return careers;
    }

    public void setCareers(List<String> careers) {
        this.careers = careers == null ? List.of() : List.copyOf(careers);
    }

    public List<String> getSubjects() {
        return subjects;
    }

    public void setSubjects(List<String> subjects) {
        this.subjects = subjects == null ? List.of() : List.copyOf(subjects);
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio == null ? "" : bio;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? "" : phone;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
