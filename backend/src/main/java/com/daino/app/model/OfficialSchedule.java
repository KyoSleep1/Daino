package com.daino.app.model;

import java.time.LocalDateTime;
import java.util.List;

public class OfficialSchedule {
    private long id;
    private long groupId;
    private String group;
    private long periodId;
    private String period;
    private String status;
    private String sourceFilename;
    private int sourcePage;
    private int sourcePageCount;
    private LocalDateTime uploadedAt;
    private Long uploadedBy;
    private LocalDateTime publishedAt;
    private List<ScheduleSlot> slots;
    private List<ScheduleWarning> warnings;

    public OfficialSchedule() {
        this.slots = List.of();
        this.warnings = List.of();
    }

    public OfficialSchedule(long id, long groupId, String group, long periodId, String period, String status,
            String sourceFilename, int sourcePage, int sourcePageCount, LocalDateTime uploadedAt, Long uploadedBy,
            LocalDateTime publishedAt, List<ScheduleSlot> slots, List<ScheduleWarning> warnings) {
        this.id = id;
        this.groupId = groupId;
        this.group = group;
        this.periodId = periodId;
        this.period = period;
        this.status = status;
        this.sourceFilename = sourceFilename;
        this.sourcePage = sourcePage;
        this.sourcePageCount = sourcePageCount;
        this.uploadedAt = uploadedAt;
        this.uploadedBy = uploadedBy;
        this.publishedAt = publishedAt;
        setSlots(slots);
        setWarnings(warnings);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSourceFilename() {
        return sourceFilename;
    }

    public void setSourceFilename(String sourceFilename) {
        this.sourceFilename = sourceFilename;
    }

    public int getSourcePage() {
        return sourcePage;
    }

    public void setSourcePage(int sourcePage) {
        this.sourcePage = sourcePage;
    }

    public int getSourcePageCount() {
        return sourcePageCount;
    }

    public void setSourcePageCount(int sourcePageCount) {
        this.sourcePageCount = sourcePageCount;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Long getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(Long uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public List<ScheduleSlot> getSlots() {
        return slots;
    }

    public void setSlots(List<ScheduleSlot> slots) {
        this.slots = slots == null ? List.of() : List.copyOf(slots);
    }

    public List<ScheduleWarning> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<ScheduleWarning> warnings) {
        this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
