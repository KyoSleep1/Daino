package com.daino.app.schedule.db.importing;

import com.daino.app.schedule.domain.repository.ScheduleImportRepository;
import java.sql.PreparedStatement;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcScheduleImportRepository implements ScheduleImportRepository {

  private final JdbcTemplate jdbc;

  public JdbcScheduleImportRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<TeacherCandidate> findTeachers() {
    return jdbc.query("""
        SELECT id, full_name FROM app_user
         WHERE active = TRUE AND UPPER(role) = 'TEACHER'
         ORDER BY full_name
        """, (rs, row) -> new TeacherCandidate(rs.getLong("id"),
        rs.getString("full_name")));
  }

  @Override
  public Set<Long> findOfferedSubjectIds(long facultyId, long groupId, long periodId) {
    return new LinkedHashSet<>(jdbc.query("""
        SELECT subject_id FROM course_offering
         WHERE faculty_id = ? AND student_group_id = ? AND academic_period_id = ?
        """, (rs, row) -> rs.getLong("subject_id"), facultyId, groupId, periodId));
  }

  @Override
  public void createOffering(long facultyId, long groupId, long periodId, long subjectId,
      long teacherId) {
    jdbc.update("""
        INSERT INTO course_offering
            (faculty_id, student_group_id, academic_period_id, subject_id, teacher_user_id)
        VALUES (?, ?, ?, ?, ?)
        """, facultyId, groupId, periodId, subjectId, teacherId);
  }

  @Override
  public List<OfferingCandidate> findOfferings(long facultyId, long groupId, long periodId) {
    return jdbc.query("""
        SELECT co.id, COALESCE(s.code, '') subject_code, s.name subject_name
          FROM course_offering co
          JOIN subject s ON s.id = co.subject_id
         WHERE co.faculty_id = ? AND co.student_group_id = ?
           AND co.academic_period_id = ? AND co.active = TRUE
         ORDER BY s.name
        """, (rs, row) -> new OfferingCandidate(rs.getLong("id"),
        rs.getString("subject_code"), rs.getString("subject_name")),
        facultyId, groupId, periodId);
  }

  @Override
  public long replaceDraft(DraftSource source) {
    jdbc.update("""
        DELETE FROM official_schedule
         WHERE student_group_id = ? AND academic_period_id = ?
        """, source.groupId(), source.periodId());
    KeyHolder key = new GeneratedKeyHolder();
    jdbc.update(connection -> {
      PreparedStatement statement = connection.prepareStatement("""
          INSERT INTO official_schedule
              (student_group_id, academic_period_id, status, source_filename, source_checksum,
               source_page, source_page_count, uploaded_by)
          VALUES (?, ?, 'DRAFT', ?, ?, ?, ?, ?)
          """, new String[]{"id"});
      statement.setLong(1, source.groupId());
      statement.setLong(2, source.periodId());
      statement.setString(3, source.filename());
      statement.setString(4, source.checksum());
      statement.setInt(5, source.sourcePage());
      statement.setInt(6, source.sourcePageCount());
      statement.setLong(7, source.uploadedBy());
      return statement;
    }, key);
    Number id = key.getKey();
    if (id == null) {
      throw new IllegalStateException("The database did not return the schedule identifier.");
    }
    return id.longValue();
  }

  @Override
  public void addSlot(long scheduleId, ImportedSlot slot) {
    jdbc.update("""
        INSERT INTO schedule_slot
            (official_schedule_id, day_of_week, start_time, end_time, subject_text,
             subject_code_text, teacher_text, room, course_offering_id, match_confidence,
             needs_review)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """, scheduleId, slot.day().name(), slot.startTime(), slot.endTime(),
        slot.subjectName(), nullable(slot.subjectCode()), nullable(slot.teacher()),
        nullable(slot.room()), slot.offeringId(), slot.confidence(), slot.needsReview());
  }

  @Override
  public void addWarning(long scheduleId, String type, String message, String rawValue) {
    jdbc.update("""
        INSERT INTO schedule_parse_warning
            (official_schedule_id, warning_type, message, raw_value)
        VALUES (?, ?, ?, ?)
        """, scheduleId, type, message, rawValue);
  }

  private String nullable(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
