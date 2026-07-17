package com.daino.app.infrastructure.persistence.jdbc;

import java.sql.PreparedStatement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import com.daino.app.application.calendar.CalendarRepository;
import com.daino.app.domain.user.UserAccount;

@Repository
public class JdbcCalendarRepository implements CalendarRepository {
    private final JdbcTemplate jdbc;

    public JdbcCalendarRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<NoteItem> notes(long userId, LocalDate from, LocalDate to) {
        return jdbc.query("""
                SELECT id,title,note_date,note_time,info FROM user_note
                 WHERE user_id=? AND note_date BETWEEN ? AND ? ORDER BY note_date,note_time,id
                """, (rs, row) -> note(rs), userId, from, to);
    }

    @Override
    public List<SchedulePattern> schedulePatterns(UserAccount user) {
        String visibility = switch (user.role()) {
            case ADMIN -> "";
            case STUDENT -> " AND os.student_group_id=(SELECT active_group_id FROM student_profile WHERE user_id=?)";
            case TEACHER -> " AND ss.course_offering_id IN (SELECT id FROM course_offering WHERE teacher_user_id=?)";
        };
        String sql = """
                SELECT os.id schedule_id,ss.day_of_week,ss.start_time,ss.end_time,ss.subject_text,
                       ss.teacher_text,ss.room,sg.label group_label,ap.start_date,ap.end_date
                  FROM official_schedule os JOIN schedule_slot ss ON ss.official_schedule_id=os.id
                  JOIN student_group sg ON sg.id=os.student_group_id
                  JOIN academic_period ap ON ap.id=os.academic_period_id
                 WHERE os.status='published'
                """ + visibility + " ORDER BY ss.start_time,ss.id";
        Object[] arguments = user.role().name().equals("ADMIN") ? new Object[0]
                : new Object[] {user.id()};
        return jdbc.query(sql, (rs, row) -> new SchedulePattern(rs.getLong("schedule_id"),
                day(rs.getString("day_of_week")), rs.getObject("start_time", LocalTime.class),
                rs.getObject("end_time", LocalTime.class), rs.getString("subject_text"),
                rs.getString("teacher_text"), rs.getString("room"), rs.getString("group_label"),
                rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class)),
                arguments);
    }

    @Override
    public Optional<NoteItem> note(long id, long userId) {
        return jdbc.query("""
                SELECT id,title,note_date,note_time,info FROM user_note WHERE id=? AND user_id=?
                """, (rs, row) -> note(rs), id, userId).stream().findFirst();
    }

    @Override
    public long createNote(long userId, NoteDraft note) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO user_note (user_id,title,note_date,note_time,info) VALUES (?,?,?,?,?)
                    """, new String[] {"id"});
            statement.setLong(1, userId);
            statement.setString(2, note.title());
            statement.setObject(3, note.date());
            statement.setObject(4, note.time());
            statement.setString(5, note.info());
            return statement;
        }, keys);
        return keys.getKey().longValue();
    }

    @Override
    public boolean updateNote(long id, long userId, NoteDraft note) {
        return jdbc.update("""
                UPDATE user_note SET title=?,note_date=?,note_time=?,info=?,updated_at=CURRENT_TIMESTAMP
                 WHERE id=? AND user_id=?
                """, note.title(), note.date(), note.time(), note.info(), id, userId) == 1;
    }

    @Override
    public boolean deleteNote(long id, long userId) {
        return jdbc.update("DELETE FROM user_note WHERE id=? AND user_id=?", id, userId) == 1;
    }

    private NoteItem note(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new NoteItem(rs.getLong("id"), rs.getString("title"),
                rs.getObject("note_date", LocalDate.class), rs.getObject("note_time", LocalTime.class),
                rs.getString("info"));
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
}
