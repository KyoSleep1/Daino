package com.daino.app.model;

public class StudentGroup {
    private long id;
    private long facultyId;
    private String group;
    private int section;
    private int term;
    private boolean active;

    public StudentGroup() {
    }

    public StudentGroup(long id, long facultyId, String group, int section, int term, boolean active) {
        this.id = id;
        this.facultyId = facultyId;
        this.group = group;
        this.section = section;
        this.term = term;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(long facultyId) {
        this.facultyId = facultyId;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public int getSection() {
        return section;
    }

    public void setSection(int section) {
        this.section = section;
    }

    public int getTerm() {
        return term;
    }

    public void setTerm(int term) {
        this.term = term;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
