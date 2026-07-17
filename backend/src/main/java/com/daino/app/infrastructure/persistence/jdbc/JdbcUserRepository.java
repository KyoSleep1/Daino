package com.daino.app.infrastructure.persistence.jdbc;

import java.sql.PreparedStatement;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.daino.app.domain.DomainConflictException;
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.StudentNumber;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRepository;
import com.daino.app.domain.user.UserRole;

@Repository
public class JdbcUserRepository implements UserRepository {
    private static final String SELECT = """
            SELECT u.id, u.full_name, u.email, u.password_hash, u.role, u.active,
                   sp.student_number, f.name faculty_name, sg.term_number, tp.academic_area
              FROM app_user u
              LEFT JOIN student_profile sp ON sp.user_id = u.id
              LEFT JOIN faculty f ON f.id = sp.faculty_id
              LEFT JOIN student_group sg ON sg.id = sp.active_group_id
              LEFT JOIN teacher_profile tp ON tp.user_id = u.id
            """;

    private final JdbcTemplate jdbc;

    public JdbcUserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<UserAccount> findById(long id) {
        return jdbc.query(SELECT + " WHERE u.id = ?", (rs, row) -> map(rs), id)
                .stream().findFirst();
    }

    @Override
    public Optional<UserAccount> findByEmail(InstitutionalEmail email) {
        return jdbc.query(SELECT + " WHERE LOWER(u.email) = LOWER(?)", (rs, row) -> map(rs),
                email.value()).stream().findFirst();
    }

    @Override
    public UserAccount createStudent(FullName name, InstitutionalEmail email, String passwordHash,
            StudentNumber studentNumber, long facultyId, long groupId) {
        try {
            KeyHolder key = new GeneratedKeyHolder();
            jdbc.update(connection -> {
                PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO app_user (full_name, email, password_hash, role)
                        VALUES (?, ?, ?, 'student')
                        """, new String[] { "id" });
                statement.setString(1, name.value());
                statement.setString(2, email.value());
                statement.setString(3, passwordHash);
                return statement;
            }, key);
            Number id = key.getKey();
            if (id == null) {
                throw new IllegalStateException("The database did not return the user identifier.");
            }
            jdbc.update("""
                    INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id)
                    VALUES (?, ?, ?, ?)
                    """, id.longValue(), studentNumber.value(), facultyId, groupId);
            return findById(id.longValue()).orElseThrow(() ->
                    new DomainNotFoundException("El usuario recién creado no pudo recuperarse."));
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("Ya existe una cuenta con ese correo o matrícula.");
        }
    }

    @Override
    public void updatePasswordHash(long userId, String passwordHash) {
        if (jdbc.update("""
                UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
                """, passwordHash, userId) != 1) {
            throw new DomainNotFoundException("El usuario no existe.");
        }
    }

    @Override
    public UserAccount updateName(long userId, FullName name) {
        if (jdbc.update("""
                UPDATE app_user SET full_name = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
                """, name.value(), userId) != 1) {
            throw new DomainNotFoundException("El usuario no existe.");
        }
        return findById(userId)
                .orElseThrow(() -> new DomainNotFoundException("El usuario no existe."));
    }

    private UserAccount map(java.sql.ResultSet rs) throws java.sql.SQLException {
        String studentNumber = rs.getString("student_number");
        return new UserAccount(rs.getLong("id"), FullName.of(rs.getString("full_name")),
                InstitutionalEmail.of(rs.getString("email")), rs.getString("password_hash"),
                UserRole.fromPersistence(rs.getString("role")),
                studentNumber == null ? null : StudentNumber.of(studentNumber),
                rs.getString("faculty_name"), (Integer) rs.getObject("term_number"),
                rs.getString("academic_area"), rs.getBoolean("active"));
    }
}
