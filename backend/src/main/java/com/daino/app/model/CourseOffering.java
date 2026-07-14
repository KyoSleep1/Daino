package com.daino.app.model;

public class CourseOffering {
    private long id;
    private long facultyId;
    private String faculty;
    private long groupId;
    private String group;
    private long periodId;
    private String period;
    private long subjectId;
    private String subject;
    private String subjectCode;
    private long teacherId;
    private String teacher;
    private boolean active;
    private int students;

    public CourseOffering() {
    }

    public CourseOffering(long id, long facultyId, String faculty, long groupId, String group, long periodId,
            String period, long subjectId, String subject, String subjectCode, long teacherId, String teacher,
            boolean active, int students) {
        this.id = id;
        this.facultyId = facultyId;
        this.faculty = faculty;
        this.groupId = groupId;
        this.group = group;
        this.periodId = periodId;
        this.period = period;
        this.subjectId = subjectId;
        this.subject = subject;
        this.subjectCode = subjectCode;
        this.teacherId = teacherId;
        this.teacher = teacher;
        this.active = active;
        this.students = students;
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

    public String getFaculty() {
        return faculty;
    }

    public void setFaculty(String faculty) {
        this.faculty = faculty;
    }

    public long getGroupId() {
        return groupId;
    }

    public void setGroupId(long groupId) {
        this.groupId = groupId;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public long getPeriodId() {
        return periodId;
    }

    public void setPeriodId(long periodId) {
        this.periodId = periodId;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(long subjectId) {
        this.subjectId = subjectId;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public void setSubjectCode(String subjectCode) {
        this.subjectCode = subjectCode;
    }

    public long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(long teacherId) {
        this.teacherId = teacherId;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getStudents() {
        return students;
    }

    public void setStudents(int students) {
        this.students = students;
    }
}
