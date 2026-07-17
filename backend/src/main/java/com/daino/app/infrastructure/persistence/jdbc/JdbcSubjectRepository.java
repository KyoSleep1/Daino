package com.daino.app.infrastructure.persistence.jdbc;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.daino.app.domain.DomainConflictException;
import com.daino.app.domain.academic.Subject;
import com.daino.app.domain.academic.SubjectCode;
import com.daino.app.domain.academic.SubjectRepository;

@Repository
public class JdbcSubjectRepository implements SubjectRepository {
    private static final String SELECT = """
            SELECT id, name, code, credits, COALESCE(description, '') description, active
              FROM subject
            """;

    private final JdbcTemplate jdbc;

    public JdbcSubjectRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Subject> findAll() {
        return jdbc.query(SELECT + " ORDER BY name", (rs, row) -> map(rs));
    }

    @Override
    public Optional<Subject> findById(long id) {
        return jdbc.query(SELECT + " WHERE id = ?", (rs, row) -> map(rs), id)
                .stream().findFirst();
    }

    @Override
    public Optional<Subject> findByCode(SubjectCode code) {
        return jdbc.query(SELECT + " WHERE UPPER(code) = UPPER(?)", (rs, row) -> map(rs),
                code.value()).stream().findFirst();
    }

    @Override
    public Subject save(Subject subject) {
        try {
            if (subject.id() == 0) {
                KeyHolder key = new GeneratedKeyHolder();
                jdbc.update(connection -> {
                    PreparedStatement statement = connection.prepareStatement("""
                            INSERT INTO subject (name, code, credits, description, active)
                            VALUES (?, ?, ?, ?, ?)
                            """, new String[] { "id" });
                    bind(statement, subject);
                    return statement;
                }, key);
                Number id = key.getKey();
                if (id == null) {
                    throw new IllegalStateException("The database did not return the subject identifier.");
                }
                return subject.withId(id.longValue());
            }
            jdbc.update("""
                    UPDATE subject
                       SET name = ?, code = ?, credits = ?, description = ?, active = ?
                     WHERE id = ?
                    """, subject.name(), codeValue(subject), subject.credits(), subject.description(),
                    subject.active(), subject.id());
            return subject;
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("Ya existe una materia con ese código.");
        }
    }

    @Override
    public void deleteById(long id) {
        try {
            jdbc.update("DELETE FROM subject WHERE id = ?", id);
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException(
                    "No se puede eliminar una materia que tiene ofertas académicas relacionadas.");
        }
    }

    private void bind(PreparedStatement statement, Subject subject) throws java.sql.SQLException {
        statement.setString(1, subject.name());
        statement.setString(2, codeValue(subject));
        statement.setInt(3, subject.credits());
        statement.setString(4, subject.description().isBlank() ? null : subject.description());
        statement.setBoolean(5, subject.active());
    }

    private Subject map(java.sql.ResultSet rs) throws java.sql.SQLException {
        String code = rs.getString("code");
        return Subject.restore(rs.getLong("id"), rs.getString("name"),
                code == null || code.isBlank() ? null : SubjectCode.of(code), rs.getInt("credits"),
                rs.getString("description"), rs.getBoolean("active"));
    }

    private String codeValue(Subject subject) {
        return subject.code() == null ? null : subject.code().value();
    }
}
