package com.daino.app.model;

public class ScheduleSlot {
    private long id;
    private String day;
    private String startTime;
    private String endTime;
    private String subjectCode;
    private String subjectName;
    private String teacher;
    private String room;
    private Long courseOfferingId;
    private Double matchConfidence;
    private boolean needsReview;

    public ScheduleSlot(String day, String startTime, String endTime, String subjectCode, String subjectName,
            String teacher, String room) {
        this(0L, day, startTime, endTime, subjectCode, subjectName, teacher, room, null, null, true);
    }

    public ScheduleSlot() {
        this(0L, "", "", "", "", "", "", "", null, null, true);
    }

    public ScheduleSlot(long id, String day, String startTime, String endTime, String subjectCode,
            String subjectName, String teacher, String room, Long courseOfferingId, Double matchConfidence,
            boolean needsReview) {
        this.id = id;
        setDay(day);
        setStartTime(startTime);
        setEndTime(endTime);
        setSubjectCode(subjectCode);
        setSubjectName(subjectName);
        setTeacher(teacher);
        setRoom(room);
        this.courseOfferingId = courseOfferingId;
        this.matchConfidence = matchConfidence;
        this.needsReview = needsReview;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = normalize(day);
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = normalize(startTime);
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = normalize(endTime);
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public void setSubjectCode(String subjectCode) {
        this.subjectCode = normalize(subjectCode);
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = normalize(subjectName);
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = normalize(teacher);
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = normalize(room);
    }

    public Long getCourseOfferingId() {
        return courseOfferingId;
    }

    public void setCourseOfferingId(Long courseOfferingId) {
        this.courseOfferingId = courseOfferingId;
    }

    public Double getMatchConfidence() {
        return matchConfidence;
    }

    public void setMatchConfidence(Double matchConfidence) {
        this.matchConfidence = matchConfidence;
    }

    public boolean isNeedsReview() {
        return needsReview;
    }

    public void setNeedsReview(boolean needsReview) {
        this.needsReview = needsReview;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
