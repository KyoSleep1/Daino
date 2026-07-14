package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.JdbcInsertHelper.insert;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.model.UserNote;

@Service
public class UserNoteService {
    private final JdbcTemplate jdbc;

    public UserNoteService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<UserNote> notesForUser(long userId) {
        return jdbc.query("""
                SELECT id, user_id, title, note_date, note_time, info
                  FROM user_note
                 WHERE user_id=?
                 ORDER BY note_date, note_time
                """, (rs, row) -> mapNote(rs), userId);
    }

    @Transactional
    public UserNote createNote(long userId, String title, LocalDate date, LocalTime time, String info) {
        long id = insert(jdbc, """
                INSERT INTO user_note (user_id, title, note_date, note_time, info)
                VALUES (?, ?, ?, ?, ?)
                """, userId, requireText(title, "El titulo es obligatorio."), date, time,
                info == null ? "" : info.trim());
        return requireNote(id);
    }

    @Transactional
    public UserNote updateNote(long id, long userId, String title, LocalDate date, LocalTime time,
            String info) {
        int updated = jdbc.update("""
                UPDATE user_note
                   SET title=?, note_date=?, note_time=?, info=?, updated_at=CURRENT_TIMESTAMP
                 WHERE id=? AND user_id=?
                """, requireText(title, "El titulo es obligatorio."), date, time,
                info == null ? "" : info.trim(), id, userId);
        if (updated == 0) {
            throw ApiException.forbidden("No puedes editar esta nota.");
        }
        return requireNote(id);
    }

    @Transactional
    public void deleteNote(long id, long userId) {
        if (jdbc.update("DELETE FROM user_note WHERE id=? AND user_id=?", id, userId) == 0) {
            throw ApiException.forbidden("No puedes eliminar esta nota.");
        }
    }

    private UserNote requireNote(long id) {
        return jdbc.query("""
                SELECT id, user_id, title, note_date, note_time, info FROM user_note WHERE id=?
                """, (rs, row) -> mapNote(rs), id).stream().findFirst()
                .orElseThrow(() -> ApiException.badRequest("La nota no existe."));
    }

    private UserNote mapNote(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new UserNote(rs.getLong("id"), rs.getLong("user_id"), rs.getString("title"),
                rs.getObject("note_date", LocalDate.class), rs.getObject("note_time", LocalTime.class),
                rs.getString("info"));
    }
}
