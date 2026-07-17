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
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.academic.Faculty;
import com.daino.app.domain.academic.FacultyRepository;
import com.daino.app.domain.academic.GroupGenerationPolicy.GroupCoordinates;

@Repository
public class JdbcFacultyRepository implements FacultyRepository {
    private final JdbcTemplate jdbc;

    public JdbcFacultyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Faculty> findAll() {
        return jdbc.query("SELECT id, name, acronym, active FROM faculty ORDER BY acronym",
                (rs, row) -> map(rs));
    }

    @Override
    public Optional<Faculty> findById(long id) {
        return jdbc.query("SELECT id, name, acronym, active FROM faculty WHERE id = ?",
                (rs, row) -> map(rs), id).stream().findFirst();
    }

    @Override
    public Faculty create(Faculty faculty, List<GroupCoordinates> groups) {
        try {
            KeyHolder key = new GeneratedKeyHolder();
            jdbc.update(connection -> {
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO faculty (name, acronym, active) VALUES (?, ?, ?)",
                        new String[] { "id" });
                statement.setString(1, faculty.name());
                statement.setString(2, faculty.acronym());
                statement.setBoolean(3, faculty.active());
                return statement;
            }, key);
            Number id = key.getKey();
            if (id == null) {
                throw new IllegalStateException("The database did not return the faculty identifier.");
            }
            for (GroupCoordinates group : groups) {
                jdbc.update("""
                        INSERT INTO student_group (faculty_id, section_number, term_number, label)
                        VALUES (?, ?, ?, ?)
                        """, id.longValue(), group.section(), group.term(), group.label());
            }
            return faculty.withId(id.longValue());
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("Ya existe una facultad con ese nombre o siglas.");
        }
    }

    @Override
    public Faculty save(Faculty faculty) {
        try {
            if (jdbc.update("""
                    UPDATE faculty SET name = ?, acronym = ?, active = ? WHERE id = ?
                    """, faculty.name(), faculty.acronym(), faculty.active(), faculty.id()) != 1) {
                throw new DomainNotFoundException("La facultad no existe.");
            }
            return faculty;
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("Ya existe una facultad con ese nombre o siglas.");
        }
    }

    @Override
    public boolean groupBelongsToFaculty(long groupId, long facultyId) {
        Long count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM student_group WHERE id = ? AND faculty_id = ? AND active = TRUE
                """, Long.class, groupId, facultyId);
        return count != null && count == 1;
    }

    private Faculty map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return Faculty.restore(rs.getLong("id"), rs.getString("name"), rs.getString("acronym"),
                rs.getBoolean("active"));
    }
}
