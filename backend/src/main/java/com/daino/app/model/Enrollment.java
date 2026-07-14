package com.daino.app.model;

public class Enrollment {
    private long studentId;
    private long groupId;
    private long facultyId;
    private String career;
    private String group;
    private int term;

    public Enrollment() {
    }

    public Enrollment(long studentId, long groupId, long facultyId, String career, String group, int term) {
        this.studentId = studentId;
        this.groupId = groupId;
        this.facultyId = facultyId;
        this.career = career;
        this.group = group;
        this.term = term;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public long getGroupId() {
        return groupId;
    }

    public void setGroupId(long groupId) {
        this.groupId = groupId;
    }

    public long getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(long facultyId) {
        this.facultyId = facultyId;
    }

    public String getCareer() {
        return career;
    }

    public void setCareer(String career) {
        this.career = career;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public int getTerm() {
        return term;
    }

    public void setTerm(int term) {
        this.term = term;
    }
}
