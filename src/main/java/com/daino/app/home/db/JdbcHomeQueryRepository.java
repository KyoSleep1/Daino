package com.daino.app.home.db;

import com.daino.app.home.domain.HomeQueryRepository;
import com.daino.app.user.domain.account.UserAccount;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.Locale;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcHomeQueryRepository implements HomeQueryRepository {

  private final JdbcTemplate jdbc;

  public JdbcHomeQueryRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public HomeSnapshot load(UserAccount user) {
    return switch (user.role()) {
      case ADMIN -> administratorHome();
      case TEACHER -> teacherHome(user.id());
      case STUDENT -> studentHome(user.id());
    };
  }

  private HomeSnapshot administratorHome() {
    List<Metric> metrics = List.of(
        metric("Usuarios activos", count("SELECT COUNT(*) FROM app_user WHERE active = TRUE"),
            "blue"),
        metric("Profesores",
            count("SELECT COUNT(*) FROM app_user WHERE UPPER(role) = 'TEACHER' AND active = TRUE"),
            "green"),
        metric("Materias", count("SELECT COUNT(*) FROM subject WHERE active = TRUE"), "amber"),
        metric("Horarios publicados",
            count("SELECT COUNT(*) FROM official_schedule WHERE UPPER(status) = 'PUBLISHED'"), "blue"));
    List<HomeItem> offerings = jdbc.query("""
        SELECT s.name subject_name, sg.label group_label, u.full_name teacher_name
          FROM course_offering co
          JOIN subject s ON s.id = co.subject_id
          JOIN student_group sg ON sg.id = co.student_group_id
          JOIN app_user u ON u.id = co.teacher_user_id
         WHERE co.active = TRUE
         ORDER BY co.id DESC
         LIMIT 5
        """, (rs, row) -> new HomeItem(rs.getString("subject_name"),
        "Grupo " + rs.getString("group_label"), rs.getString("teacher_name")));
    return new HomeSnapshot("Panel de administración",
        "Resumen académico y operativo de Daino.", metrics,
        "Asignaciones académicas recientes", offerings, "Avisos recientes", recentNotices(null));
  }

  private HomeSnapshot teacherHome(long userId) {
    List<Metric> metrics = List.of(
        metric("Grupos asignados", count(
            "SELECT COUNT(DISTINCT student_group_id) FROM course_offering WHERE teacher_user_id = ? AND active = TRUE",
            userId), "blue"),
        metric("Materias asignadas", count(
            "SELECT COUNT(DISTINCT subject_id) FROM course_offering WHERE teacher_user_id = ? AND active = TRUE",
            userId), "green"),
        metric("Alumnos", count("""
            SELECT COUNT(*) FROM student_profile sp
             WHERE sp.active_group_id IN
                   (SELECT student_group_id FROM course_offering WHERE teacher_user_id = ? AND active = TRUE)
            """, userId), "amber"),
        metric("Notificaciones sin leer", unread(userId), "blue"));
    List<HomeItem> groups = jdbc.query("""
        SELECT DISTINCT sg.label group_label, f.acronym faculty, s.name subject_name
          FROM course_offering co
          JOIN student_group sg ON sg.id = co.student_group_id
          JOIN faculty f ON f.id = co.faculty_id
          JOIN subject s ON s.id = co.subject_id
         WHERE co.teacher_user_id = ? AND co.active = TRUE
         ORDER BY f.acronym, sg.label, s.name
         LIMIT 6
        """, (rs, row) -> new HomeItem("Grupo " + rs.getString("group_label"),
        rs.getString("faculty"), rs.getString("subject_name")), userId);
    return new HomeSnapshot("Inicio del profesor", "Tus grupos, materias y avisos de hoy.",
        metrics, "Grupos asignados", groups, "Avisos recientes", recentNotices(userId));
  }

  private HomeSnapshot studentHome(long userId) {
    List<Metric> metrics = List.of(
        metric("Materias", count("""
            SELECT COUNT(DISTINCT co.subject_id) FROM course_offering co
             WHERE co.student_group_id =
                   (SELECT active_group_id FROM student_profile WHERE user_id = ?)
               AND co.active = TRUE
            """, userId), "blue"),
        metric("Profesores", count("""
            SELECT COUNT(DISTINCT co.teacher_user_id) FROM course_offering co
             WHERE co.student_group_id =
                   (SELECT active_group_id FROM student_profile WHERE user_id = ?)
               AND co.active = TRUE
            """, userId), "green"),
        metric("Clases en horario", count("""
            SELECT COUNT(*) FROM schedule_slot ss
            JOIN official_schedule os ON os.id = ss.official_schedule_id
             WHERE os.student_group_id =
                   (SELECT active_group_id FROM student_profile WHERE user_id = ?)
               AND UPPER(os.status) = 'PUBLISHED'
            """, userId), "amber"),
        metric("Notificaciones sin leer", unread(userId), "blue"));
    List<HomeItem> schedule = jdbc.query("""
        SELECT ss.subject_text, ss.day_of_week, ss.start_time, ss.room
          FROM schedule_slot ss
          JOIN official_schedule os ON os.id = ss.official_schedule_id
         WHERE os.student_group_id =
               (SELECT active_group_id FROM student_profile WHERE user_id = ?)
           AND UPPER(os.status) = 'PUBLISHED'
         ORDER BY ss.day_of_week, ss.start_time
         LIMIT 6
        """, (rs, row) -> new HomeItem(rs.getString("subject_text"),
        dayLabel(rs.getString("day_of_week")) + " · "
            + time(rs.getObject("start_time", LocalTime.class)),
        rs.getString("room") == null ? "Sin aula" : rs.getString("room")), userId);
    return new HomeSnapshot("Inicio del alumno", "Tu actividad académica en un solo lugar.",
        metrics, "Horario", schedule, "Avisos recientes", recentNotices(userId));
  }

  private List<HomeItem> recentNotices(Long userId) {
    if (userId == null) {
      return jdbc.query("""
          SELECT n.title, n.message, creator.full_name sender
            FROM notification n
            JOIN app_user creator ON creator.id = n.created_by
           ORDER BY n.created_at DESC
           LIMIT 5
          """, (rs, row) -> notice(rs));
    }
    return jdbc.query("""
        SELECT n.title, n.message, creator.full_name sender
          FROM notification_recipient nr
          JOIN notification n ON n.id = nr.notification_id
          JOIN app_user creator ON creator.id = n.created_by
         WHERE nr.user_id = ?
         ORDER BY n.created_at DESC
         LIMIT 5
        """, (rs, row) -> notice(rs), userId);
  }

  private HomeItem notice(java.sql.ResultSet rs) throws java.sql.SQLException {
    String message = rs.getString("message");
    String preview = message.length() > 80 ? message.substring(0, 80) + "…" : message;
    return new HomeItem(rs.getString("title"), preview, rs.getString("sender"));
  }

  private long unread(long userId) {
    return count(
        "SELECT COUNT(*) FROM notification_recipient WHERE user_id = ? AND read_at IS NULL",
        userId);
  }

  private long count(String sql, Object... arguments) {
    Long value = jdbc.queryForObject(sql, Long.class, arguments);
    return value == null ? 0 : value;
  }

  private Metric metric(String label, long value, String tone) {
    return new Metric(label, value, tone);
  }

  private String time(LocalTime value) {
    return value == null ? "" : value.toString();
  }

  private String dayLabel(String value) {
    if (value == null || value.isBlank()) {
      return "Día sin definir";
    }
    String normalized = value.strip().toLowerCase(Locale.ROOT);
    DayOfWeek day = switch (normalized) {
      case "lunes", "monday" -> DayOfWeek.MONDAY;
      case "martes", "tuesday" -> DayOfWeek.TUESDAY;
      case "miercoles", "miércoles", "wednesday" -> DayOfWeek.WEDNESDAY;
      case "jueves", "thursday" -> DayOfWeek.THURSDAY;
      case "viernes", "friday" -> DayOfWeek.FRIDAY;
      case "sabado", "sábado", "saturday" -> DayOfWeek.SATURDAY;
      case "domingo", "sunday" -> DayOfWeek.SUNDAY;
      default -> null;
    };
    if (day == null) {
      return "Día sin definir";
    }
    String label = day.getDisplayName(java.time.format.TextStyle.FULL,
        Locale.forLanguageTag("es-MX"));
    return Character.toUpperCase(label.charAt(0)) + label.substring(1);
  }
}
