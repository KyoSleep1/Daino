package com.daino.app.schedule.domain.repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public interface ScheduleImportRepository {

  List<TeacherCandidate> findTeachers();

  TeacherCandidate createInactiveTeacher(String name, String email, String passwordHash);

  void deactivateOfferings(long facultyId, long groupId, long periodId);

  void createOffering(long facultyId, long groupId, long periodId, long subjectId,
      long teacherId);

  List<OfferingCandidate> findOfferings(long facultyId, long groupId, long periodId);

  long replaceDraft(DraftSource source);

  void addSlot(long scheduleId, ImportedSlot slot);

  void addWarning(long scheduleId, String type, String message, String rawValue);

  record TeacherCandidate(long id, String name) {

  }

  record OfferingCandidate(long id, String subjectCode, String subjectName) {

  }

  record DraftSource(long groupId, long periodId, String filename, String checksum,
                     int sourcePage, int sourcePageCount, long uploadedBy) {

  }

  record ImportedSlot(DayOfWeek day, LocalTime startTime, LocalTime endTime,
                      String subjectCode, String subjectName, String teacher, String room,
                      Long offeringId, Double confidence) {

    public boolean needsReview() {
      return false;
    }
  }
}
