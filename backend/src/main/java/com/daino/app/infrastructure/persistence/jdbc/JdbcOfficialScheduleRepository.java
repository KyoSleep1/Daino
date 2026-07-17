package com.daino.app.infrastructure.persistence.jdbc;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.daino.app.domain.schedule.OfficialSchedule;
import com.daino.app.domain.schedule.OfficialScheduleRepository;
import com.daino.app.domain.schedule.ScheduleSlot;
import com.daino.app.domain.schedule.ScheduleStatus;
import com.daino.app.domain.schedule.ScheduleWarning;

@Repository
public class JdbcOfficialScheduleRepository implements OfficialScheduleRepository {
    private final JdbcTemplate jdbc;

    public JdbcOfficialScheduleRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<OfficialSchedule> findById(long id) {
        return jdbc.query("""
                SELECT os.id,os.student_group_id,sg.label group_label,os.academic_period_id,
                       ap.name period_name,os.status,os.source_filename,os.published_at
                  FROM official_schedule os
                  JOIN student_group sg ON sg.id=os.student_group_id
                  JOIN academic_period ap ON ap.id=os.academic_period_id
                 WHERE os.id=?
                """, (rs, row) -> new OfficialSchedule(rs.getLong("id"),
                rs.getLong("student_group_id"), rs.getString("group_label"),
                rs.getLong("academic_period_id"), rs.getString("period_name"),
                ScheduleStatus.fromPersistence(rs.getString("status")),
                rs.getString("source_filename"),
                rs.getObject("published_at", LocalDateTime.class), slots(id), warnings(id)), id)
                .stream().findFirst();
    }

    @Override
    public void saveAssignment(long scheduleId, ScheduleSlot slot) {
        jdbc.update("""
                UPDATE schedule_slot
                   SET course_offering_id=?,room=?,match_confidence=?,needs_review=?
                 WHERE id=? AND official_schedule_id=?
                """, slot.courseOfferingId(), blankToNull(slot.room()), slot.matchConfidence(),
                slot.needsReview(), slot.id(), scheduleId);
    }

    @Override
    public void saveResolution(long scheduleId, ScheduleWarning warning) {
        jdbc.update("""
                UPDATE schedule_parse_warning
                   SET resolved=?,resolved_by=?,resolved_at=?
                 WHERE id=? AND official_schedule_id=?
                """, warning.resolved(), warning.resolvedBy(), warning.resolvedAt(), warning.id(),
                scheduleId);
    }

    @Override
    public void publish(OfficialSchedule schedule) {
        jdbc.update("""
                UPDATE official_schedule SET status='archived'
                 WHERE student_group_id=? AND academic_period_id=? AND status='published' AND id<>?
                """, schedule.groupId(), schedule.periodId(), schedule.id());
        jdbc.update("UPDATE official_schedule SET status=?,published_at=? WHERE id=?",
                schedule.status().persistenceValue(), schedule.publishedAt(), schedule.id());
    }

    @Override
    public void archive(OfficialSchedule schedule) {
        jdbc.update("UPDATE official_schedule SET status=? WHERE id=?",
                schedule.status().persistenceValue(), schedule.id());
    }

    @Override
    public List<OfferingOption> offerings(long scheduleId) {
        return jdbc.query("""
                SELECT co.id,CONCAT(COALESCE(s.code,''),' · ',s.name,' · ',u.full_name) label
                  FROM official_schedule os JOIN course_offering co
                    ON co.student_group_id=os.student_group_id
                   AND co.academic_period_id=os.academic_period_id
                  JOIN subject s ON s.id=co.subject_id
                  JOIN app_user u ON u.id=co.teacher_user_id
                 WHERE os.id=? ORDER BY s.name,u.full_name
                """, (rs, row) -> new OfferingOption(rs.getLong("id"), rs.getString("label")),
                scheduleId);
    }

    @Override
    public List<PeriodOption> periods() {
        return jdbc.query("SELECT id,name FROM academic_period ORDER BY start_date DESC",
                (rs, row) -> new PeriodOption(rs.getLong(1), rs.getString(2)));
    }

    @Override
    public List<ScheduleSummary> recent() {
        return jdbc.query("""
                SELECT os.id,sg.label group_label,ap.name period_name,os.status,os.source_filename
                  FROM official_schedule os JOIN student_group sg ON sg.id=os.student_group_id
                  JOIN academic_period ap ON ap.id=os.academic_period_id
                 ORDER BY os.uploaded_at DESC,os.id DESC LIMIT 30
                """, (rs, row) -> new ScheduleSummary(rs.getLong("id"),
                rs.getString("group_label"), rs.getString("period_name"),
                ScheduleStatus.fromPersistence(rs.getString("status")),
                rs.getString("source_filename")));
    }

    private List<ScheduleSlot> slots(long scheduleId) {
        return jdbc.query("""
                SELECT * FROM schedule_slot WHERE official_schedule_id=?
                 ORDER BY day_of_week,start_time,id
                """, (rs, row) -> new ScheduleSlot(rs.getLong("id"), day(rs.getString("day_of_week")),
                rs.getObject("start_time", LocalTime.class), rs.getObject("end_time", LocalTime.class),
                rs.getString("subject_code_text"), rs.getString("subject_text"),
                rs.getString("teacher_text"), rs.getString("room"),
                rs.getObject("course_offering_id", Long.class),
                rs.getObject("match_confidence", Double.class), rs.getBoolean("needs_review")),
                scheduleId);
    }

    private List<ScheduleWarning> warnings(long scheduleId) {
        return jdbc.query("""
                SELECT * FROM schedule_parse_warning WHERE official_schedule_id=? ORDER BY id
                """, (rs, row) -> new ScheduleWarning(rs.getLong("id"),
                rs.getString("warning_type"), rs.getString("message"), rs.getString("raw_value"),
                rs.getBoolean("resolved"), rs.getObject("resolved_by", Long.class),
                rs.getObject("resolved_at", LocalDateTime.class)), scheduleId);
    }

    private DayOfWeek day(String value) {
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "lunes", "monday" -> DayOfWeek.MONDAY;
            case "martes", "tuesday" -> DayOfWeek.TUESDAY;
            case "miercoles", "miércoles", "wednesday" -> DayOfWeek.WEDNESDAY;
            case "jueves", "thursday" -> DayOfWeek.THURSDAY;
            case "viernes", "friday" -> DayOfWeek.FRIDAY;
            case "sabado", "sábado", "saturday" -> DayOfWeek.SATURDAY;
            case "domingo", "sunday" -> DayOfWeek.SUNDAY;
            default -> DayOfWeek.valueOf(normalized.toUpperCase(Locale.ROOT));
        };
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
