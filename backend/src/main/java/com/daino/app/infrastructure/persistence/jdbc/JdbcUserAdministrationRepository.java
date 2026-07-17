package com.daino.app.infrastructure.persistence.jdbc;

import java.sql.PreparedStatement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.daino.app.application.user.UserAdministrationRepository;
import com.daino.app.domain.DomainConflictException;
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.user.UserRole;

@Repository
public class JdbcUserAdministrationRepository implements UserAdministrationRepository {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public JdbcUserAdministrationRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    @Override
    public UserPage findPage(UserFilter filter) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        Map<String, Object> values = new HashMap<>();
        if (!filter.query().isBlank()) {
            where.append(" AND (LOWER(u.full_name) LIKE :query OR LOWER(u.email) LIKE :query)");
            values.put("query", "%" + filter.query().toLowerCase() + "%");
        }
        if (filter.role() != null) {
            where.append(" AND u.role = :role");
            values.put("role", filter.role().persistenceValue());
        }
        if (filter.active() != null) {
            where.append(" AND u.active = :active");
            values.put("active", filter.active());
        }
        long total = namedJdbc.queryForObject("SELECT COUNT(*) FROM app_user u" + where,
                values, Long.class);
        values.put("limit", filter.size());
        values.put("offset", (filter.page() - 1) * filter.size());
        List<UserListItem> items = namedJdbc.query("""
                SELECT u.id, u.full_name, u.email, u.role, u.active,
                       COALESCE(f.name, tp.academic_area, 'Administración') detail
                  FROM app_user u
                  LEFT JOIN student_profile sp ON sp.user_id = u.id
                  LEFT JOIN faculty f ON f.id = sp.faculty_id
                  LEFT JOIN teacher_profile tp ON tp.user_id = u.id
                """ + where + " ORDER BY u.full_name LIMIT :limit OFFSET :offset",
                values, (rs, row) -> new UserListItem(rs.getLong("id"), rs.getString("full_name"),
                        rs.getString("email"), UserRole.fromPersistence(rs.getString("role")),
                        rs.getBoolean("active"), rs.getString("detail")));
        return new UserPage(items, total, filter.page(), filter.size());
    }

    @Override
    public Optional<UserDetails> findDetails(long id) {
        return jdbc.query("""
                SELECT u.id, u.full_name, u.email, u.role, u.active,
                       sp.faculty_id, sp.active_group_id, tp.academic_area
                  FROM app_user u
                  LEFT JOIN student_profile sp ON sp.user_id = u.id
                  LEFT JOIN teacher_profile tp ON tp.user_id = u.id
                 WHERE u.id = ?
                """, (rs, row) -> new UserDetails(rs.getLong("id"), rs.getString("full_name"),
                rs.getString("email"), UserRole.fromPersistence(rs.getString("role")),
                rs.getBoolean("active"), (Long) rs.getObject("faculty_id"),
                (Long) rs.getObject("active_group_id"), rs.getString("academic_area")), id)
                .stream().findFirst();
    }

    @Override
    public long create(UserData data) {
        try {
            KeyHolder key = new GeneratedKeyHolder();
            jdbc.update(connection -> {
                PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO app_user (full_name, email, password_hash, role, active)
                        VALUES (?, ?, ?, ?, ?)
                        """, new String[] { "id" });
                statement.setString(1, data.name().value());
                statement.setString(2, data.email().value());
                statement.setString(3, data.passwordHash());
                statement.setString(4, data.role().persistenceValue());
                statement.setBoolean(5, data.active());
                return statement;
            }, key);
            Number id = key.getKey();
            if (id == null) throw new IllegalStateException("The database did not return the user identifier.");
            insertProfile(id.longValue(), data);
            return id.longValue();
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("Ya existe un usuario con ese correo o matrícula.");
        }
    }

    @Override
    public void update(long id, UserData data) {
        try {
            if (jdbc.update("""
                    UPDATE app_user SET full_name = ?, email = ?, active = ?, updated_at = CURRENT_TIMESTAMP
                     WHERE id = ? AND role = ?
                    """, data.name().value(), data.email().value(), data.active(), id,
                    data.role().persistenceValue()) != 1) {
                throw new DomainNotFoundException("El usuario no existe o su rol cambió.");
            }
            if (data.passwordHash() != null) {
                jdbc.update("UPDATE app_user SET password_hash = ? WHERE id = ?", data.passwordHash(), id);
            }
            switch (data.role()) {
                case STUDENT -> jdbc.update("""
                        UPDATE student_profile SET student_number = ?, faculty_id = ?, active_group_id = ?
                         WHERE user_id = ?
                        """, data.studentNumber().value(), data.facultyId(), data.groupId(), id);
                case TEACHER -> jdbc.update("UPDATE teacher_profile SET academic_area = ? WHERE user_id = ?",
                        data.academicArea(), id);
                case ADMIN -> { }
            }
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("Ya existe un usuario con ese correo o matrícula.");
        }
    }

    @Override
    public void delete(long id) {
        try {
            if (jdbc.update("DELETE FROM app_user WHERE id = ?", id) != 1) {
                throw new DomainNotFoundException("El usuario no existe.");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException(
                    "No se puede eliminar un usuario con información académica relacionada.");
        }
    }

    @Override
    public List<CatalogOption> faculties() {
        return jdbc.query("SELECT id, name FROM faculty WHERE active = TRUE ORDER BY name",
                (rs, row) -> new CatalogOption(rs.getLong("id"), rs.getString("name")));
    }

    @Override
    public List<GroupOption> groups() {
        return jdbc.query("""
                SELECT id, faculty_id, label FROM student_group WHERE active = TRUE
                 ORDER BY faculty_id, term_number, section_number
                """, (rs, row) -> new GroupOption(rs.getLong("id"), rs.getLong("faculty_id"),
                rs.getString("label")));
    }

    private void insertProfile(long id, UserData data) {
        switch (data.role()) {
            case STUDENT -> jdbc.update("""
                    INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id)
                    VALUES (?, ?, ?, ?)
                    """, id, data.studentNumber().value(), data.facultyId(), data.groupId());
            case TEACHER -> jdbc.update(
                    "INSERT INTO teacher_profile (user_id, academic_area) VALUES (?, ?)",
                    id, data.academicArea());
            case ADMIN -> jdbc.update("INSERT INTO admin_profile (user_id) VALUES (?)", id);
        }
    }
}
