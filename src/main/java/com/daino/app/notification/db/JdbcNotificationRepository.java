package com.daino.app.notification.db;

import com.daino.app.notification.domain.NotificationRepository;
import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.notification.domain.NotificationContent;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcNotificationRepository implements NotificationRepository {

  private final JdbcTemplate jdbc;

  public JdbcNotificationRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public NotificationPage findPage(long userId, int page, int size) {
    Long total = jdbc.queryForObject("SELECT COUNT(*) FROM notification_recipient WHERE user_id=?",
        Long.class, userId);
    List<NotificationItem> items = jdbc.query("""
            SELECT n.id,n.type,creator.full_name sender,n.title,n.message,nr.read_at,n.created_at
              FROM notification_recipient nr JOIN notification n ON n.id=nr.notification_id
              JOIN app_user creator ON creator.id=n.created_by WHERE nr.user_id=?
             ORDER BY n.created_at DESC,n.id DESC LIMIT ? OFFSET ?
            """, (rs, row) -> new NotificationItem(rs.getLong("id"), rs.getString("type"),
            rs.getString("sender"), rs.getString("title"), preview(rs.getString("message")),
            rs.getTimestamp("read_at") != null, rs.getObject("created_at", LocalDateTime.class)),
        userId, size, (page - 1) * size);
    return new NotificationPage(items, total == null ? 0 : total, page, size);
  }

  @Override
  public Optional<NotificationDetails> findDetails(long id, long userId) {
    return jdbc.query("""
            SELECT n.id,n.type,creator.full_name sender,n.title,n.message,nr.read_at,n.created_at
              FROM notification_recipient nr JOIN notification n ON n.id=nr.notification_id
              JOIN app_user creator ON creator.id=n.created_by
             WHERE nr.notification_id=? AND nr.user_id=?
            """, (rs, row) -> new NotificationDetails(rs.getLong("id"), rs.getString("type"),
            rs.getString("sender"), rs.getString("title"), rs.getString("message"),
            rs.getTimestamp("read_at") != null, rs.getObject("created_at", LocalDateTime.class)), id,
        userId).stream().findFirst();
  }

  @Override
  public long unreadCount(long userId) {
    Long value = jdbc.queryForObject(
        "SELECT COUNT(*) FROM notification_recipient WHERE user_id=? AND read_at IS NULL",
        Long.class, userId);
    return value == null ? 0 : value;
  }

  @Override
  public boolean markRead(long id, long userId) {
    return jdbc.update(
        "UPDATE notification_recipient SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP) WHERE notification_id=? AND user_id=?",
        id, userId) == 1;
  }

  @Override
  public void markAllRead(long userId) {
    jdbc.update(
        "UPDATE notification_recipient SET read_at=CURRENT_TIMESTAMP WHERE user_id=? AND read_at IS NULL",
        userId);
  }

  @Override
  public Set<Long> resolveRecipients(String type, String value) {
    return switch (type) {
      case "all" -> ids("SELECT id FROM app_user WHERE active=TRUE");
      case "role" -> {
        String role = required(value, "Selecciona un rol.").toUpperCase();
          if (!Set.of("STUDENT", "TEACHER", "ADMIN").contains(role)) {
              throw new DomainValidationException("El rol seleccionado no es válido.");
          }
        yield ids("SELECT id FROM app_user WHERE active=TRUE AND UPPER(role)=?", role);
      }
      case "faculty" ->
          ids("SELECT sp.user_id FROM student_profile sp JOIN app_user u ON u.id=sp.user_id WHERE u.active=TRUE AND sp.faculty_id=?",
              number(value, "Selecciona una facultad."));
      case "group" ->
          ids("SELECT sp.user_id FROM student_profile sp JOIN app_user u ON u.id=sp.user_id WHERE u.active=TRUE AND sp.active_group_id=?",
              number(value, "Selecciona un grupo."));
      case "user" -> ids("SELECT id FROM app_user WHERE active=TRUE AND id=?",
          number(value, "Selecciona un usuario."));
      default -> throw new DomainValidationException("Tipo de destinatario no reconocido.");
    };
  }

  @Override
  public long create(long actorId, NotificationContent content, String targetType,
      String targetValue, Set<Long> recipients) {
    KeyHolder key = new GeneratedKeyHolder();
    jdbc.update(connection -> {
      PreparedStatement statement = connection.prepareStatement(
          "INSERT INTO notification (created_by,title,message,type) VALUES (?,?,?,?)",
          new String[]{"id"});
      statement.setLong(1, actorId);
      statement.setString(2, content.title());
      statement.setString(3, content.message());
      statement.setString(4, content.type());
      return statement;
    }, key);
    Number id = key.getKey();
      if (id == null) {
          throw new IllegalStateException(
              "The database did not return the notification identifier.");
      }
    jdbc.update(
        "INSERT INTO notification_target (notification_id,target_type,target_value) VALUES (?,?,?)",
        id.longValue(), targetType,
        targetValue == null || targetValue.isBlank() ? null : targetValue.strip());
      for (Long recipient : recipients) {
          jdbc.update("INSERT INTO notification_recipient (notification_id,user_id) VALUES (?,?)",
              id.longValue(), recipient);
      }
    return id.longValue();
  }

  @Override
  public List<RecipientOption> users() {
    return jdbc.query("SELECT id,full_name FROM app_user WHERE active=TRUE ORDER BY full_name",
        (rs, row) -> new RecipientOption(rs.getLong(1), rs.getString(2)));
  }

  @Override
  public List<RecipientOption> faculties() {
    return jdbc.query("SELECT id,name FROM faculty WHERE active=TRUE ORDER BY name",
        (rs, row) -> new RecipientOption(rs.getLong(1), rs.getString(2)));
  }

  @Override
  public List<RecipientOption> groups(Long teacherId) {
    if (teacherId == null) {
      return jdbc.query(
          "SELECT sg.id,CONCAT(f.acronym,' · Grupo ',sg.label) label FROM student_group sg JOIN faculty f ON f.id=sg.faculty_id WHERE sg.active=TRUE ORDER BY f.acronym,sg.term_number,sg.section_number",
          (rs, row) -> new RecipientOption(rs.getLong(1), rs.getString(2)));
    }
    return jdbc.query("""
        SELECT DISTINCT sg.id, CONCAT(f.acronym,' · Grupo ',sg.label) label,
               sg.term_number, sg.section_number
          FROM course_offering co
          JOIN student_group sg ON sg.id=co.student_group_id
          JOIN faculty f ON f.id=sg.faculty_id
         WHERE co.teacher_user_id=? AND co.active=TRUE AND sg.active=TRUE
         ORDER BY f.acronym,sg.term_number,sg.section_number
        """, (rs, row) -> new RecipientOption(rs.getLong(1), rs.getString(2)), teacherId);
  }

  @Override
  public boolean isGroupAssignedToTeacher(long groupId, long teacherId) {
    Long count = jdbc.queryForObject("""
        SELECT COUNT(*) FROM course_offering
         WHERE student_group_id=? AND teacher_user_id=? AND active=TRUE
        """, Long.class, groupId, teacherId);
    return count != null && count > 0;
  }

  private Set<Long> ids(String sql, Object... args) {
    return new LinkedHashSet<>(jdbc.query(sql, (rs, row) -> rs.getLong(1), args));
  }

  private String preview(String value) {
    return value.length() > 120 ? value.substring(0, 120) + "…" : value;
  }

  private String required(String value, String message) {
      if (value == null || value.isBlank()) {
          throw new DomainValidationException(message);
      }
    return value.strip();
  }

  private long number(String value, String message) {
    try {
      return Long.parseLong(required(value, message));
    } catch (NumberFormatException ex) {
      throw new DomainValidationException(message);
    }
  }
}
