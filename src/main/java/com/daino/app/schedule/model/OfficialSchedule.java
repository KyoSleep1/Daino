package com.daino.app.schedule.model;

import java.time.LocalDateTime;
import java.util.List;

public class OfficialSchedule {

  private final long id;
  private final long groupId;
  private final String group;
  private final long periodId;
  private final String period;
  private final String status;
  private final String sourceFilename;
  private final int sourcePage;
  private final int sourcePageCount;
  private final LocalDateTime uploadedAt;
  private final Long uploadedBy;
  private final LocalDateTime publishedAt;
  private final List<ScheduleSlot> slots;
  private final List<ScheduleWarning> warnings;

  public OfficialSchedule(long id, long groupId, String group, long periodId, String period,
      String status,
      String sourceFilename, int sourcePage, int sourcePageCount, LocalDateTime uploadedAt,
      Long uploadedBy,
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
    this.slots = slots == null ? List.of() : List.copyOf(slots);
    this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
  }

  public long getId() {
    return id;
  }

  public long getGroupId() {
    return groupId;
  }

  public String getGroup() {
    return group;
  }

  public long getPeriodId() {
    return periodId;
  }

  public String getPeriod() {
    return period;
  }

  public String getStatus() {
    return status;
  }

  public String getSourceFilename() {
    return sourceFilename;
  }

  public int getSourcePage() {
    return sourcePage;
  }

  public int getSourcePageCount() {
    return sourcePageCount;
  }

  public LocalDateTime getUploadedAt() {
    return uploadedAt;
  }

  public Long getUploadedBy() {
    return uploadedBy;
  }

  public LocalDateTime getPublishedAt() {
    return publishedAt;
  }

  public List<ScheduleSlot> getSlots() {
    return slots;
  }

  public List<ScheduleWarning> getWarnings() {
    return warnings;
  }
}
