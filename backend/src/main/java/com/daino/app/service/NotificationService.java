package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.JdbcInsertHelper.insert;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.model.NotificationItem;

@Service
public class NotificationService {
    private final JdbcTemplate jdbc;
    private final UserService users;

    public NotificationService(JdbcTemplate jdbc, UserService users) {
        this.jdbc = jdbc;
        this.users = users;
    }

    public List<NotificationItem> notificationsForUser(long userId) {
        return jdbc.query("""
                SELECT n.id, n.type, creator.full_name sender, n.title, n.message,
                       nr.read_at, n.created_at
                  FROM notification_recipient nr
                  JOIN notification n ON n.id=nr.notification_id
                  JOIN app_user creator ON creator.id=n.created_by
                 WHERE nr.user_id=?
                 ORDER BY n.created_at DESC
                """, (rs, row) -> new NotificationItem(rs.getLong("id"), rs.getString("type"),
                rs.getString("sender"), rs.getString("title"), rs.getString("message"), "",
                rs.getTimestamp("read_at") != null,
                rs.getObject("created_at", LocalDateTime.class).toLocalDate()), userId);
    }

    @Transactional
    public NotificationItem createNotification(long actorId, String title, String message, String type,
            List<NotificationTargetInput> targets) {
        String cleanTitle = requireText(title, "El titulo es obligatorio.");
        String cleanMessage = requireText(message, "El mensaje es obligatorio.");
        String cleanType = requireText(type, "El tipo es obligatorio.");
        long id = insert(jdbc, """
                INSERT INTO notification (created_by, title, message, type) VALUES (?, ?, ?, ?)
                """, actorId, cleanTitle, cleanMessage, cleanType);

        Set<Long> recipients = new LinkedHashSet<>();
        List<NotificationTargetInput> effectiveTargets = targets == null || targets.isEmpty()
                ? List.of(new NotificationTargetInput("all", null))
                : targets;
        for (NotificationTargetInput target : effectiveTargets) {
            String targetType = requireText(target.type(), "El tipo de destinatario es obligatorio.")
                    .toLowerCase(Locale.ROOT);
            jdbc.update("""
                    INSERT INTO notification_target (notification_id, target_type, target_value)
                    VALUES (?, ?, ?)
                    """, id, targetType, target.value());
            recipients.addAll(targetUsers(targetType, target.value()));
        }
        for (Long recipient : recipients) {
            jdbc.update("""
                    INSERT INTO notification_recipient (notification_id, user_id) VALUES (?, ?)
                    """, id, recipient);
        }
        return notificationsForUser(actorId).stream().filter(item -> item.getId() == id).findFirst()
                .orElse(new NotificationItem(id, cleanType, users.requireUser(actorId).getName(), cleanTitle,
                        cleanMessage, "", false, LocalDate.now()));
    }

    @Transactional
    public NotificationItem openNotification(long id, long userId) {
        jdbc.update("""
                UPDATE notification_recipient SET read_at=CURRENT_TIMESTAMP
                 WHERE notification_id=? AND user_id=?
                """, id, userId);
        return notificationsForUser(userId).stream().filter(item -> item.getId() == id).findFirst()
                .orElseThrow(() -> ApiException.badRequest("La notificacion no existe."));
    }

    @Transactional
    public void markAllNotificationsRead(long userId) {
        jdbc.update("""
                UPDATE notification_recipient SET read_at=CURRENT_TIMESTAMP
                 WHERE user_id=? AND read_at IS NULL
                """, userId);
    }

    private Set<Long> targetUsers(String type, String value) {
        return switch (type) {
            case "all" -> new LinkedHashSet<>(jdbc.query(
                    "SELECT id FROM app_user WHERE active=TRUE", (rs, row) -> rs.getLong(1)));
            case "role" -> new LinkedHashSet<>(jdbc.query(
                    "SELECT id FROM app_user WHERE active=TRUE AND role=?", (rs, row) -> rs.getLong(1),
                    requireText(value, "El rol es obligatorio.")));
            case "faculty" -> new LinkedHashSet<>(jdbc.query("""
                    SELECT sp.user_id FROM student_profile sp
                    JOIN app_user u ON u.id=sp.user_id
                    WHERE u.active=TRUE AND sp.faculty_id=?
                    """, (rs, row) -> rs.getLong(1),
                    Long.parseLong(requireText(value, "La faculty es obligatoria."))));
            case "group" -> new LinkedHashSet<>(jdbc.query("""
                    SELECT sp.user_id FROM student_profile sp
                    JOIN app_user u ON u.id=sp.user_id
                    WHERE u.active=TRUE AND sp.active_group_id=?
                    """, (rs, row) -> rs.getLong(1),
                    Long.parseLong(requireText(value, "El grupo es obligatorio."))));
            case "user" -> Set.of(users.requireUser(
                    Long.parseLong(requireText(value, "El usuario es obligatorio."))).getId());
            default -> throw ApiException.badRequest("Tipo de destinatario no reconocido.");
        };
    }

    public record NotificationTargetInput(String type, String value) {
    }
}
