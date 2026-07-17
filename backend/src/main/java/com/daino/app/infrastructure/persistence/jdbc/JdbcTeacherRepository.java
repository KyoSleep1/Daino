package com.daino.app.infrastructure.persistence.jdbc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.daino.app.application.teacher.TeacherQueryRepository;
import com.daino.app.domain.DomainConflictException;
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.Teacher;
import com.daino.app.domain.user.TeacherRepository;
import com.daino.app.domain.user.UserAccount;

@Repository
public class JdbcTeacherRepository implements TeacherRepository, TeacherQueryRepository {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public JdbcTeacherRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    @Override
    public Optional<Teacher> findById(long userId) {
        return jdbc.query("""
                SELECT u.id, u.full_name, u.email, tp.academic_area,
                       COALESCE(tp.biography, '') biography,
                       COALESCE(tp.contact, '') contact, u.active
                  FROM app_user u
                  JOIN teacher_profile tp ON tp.user_id = u.id
                 WHERE u.id = ? AND u.role = 'teacher'
                """, (rs, row) -> new Teacher(rs.getLong("id"),
                FullName.of(rs.getString("full_name")), InstitutionalEmail.of(rs.getString("email")),
                rs.getString("academic_area"), rs.getString("biography"), rs.getString("contact"),
                rs.getBoolean("active")), userId).stream().findFirst();
    }

    @Override
    public Teacher saveProfile(Teacher teacher) {
        jdbc.update("""
                UPDATE app_user SET full_name = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
                """, teacher.name().value(), teacher.userId());
        if (jdbc.update("""
                UPDATE teacher_profile
                   SET academic_area = ?, biography = ?, contact = ?
                 WHERE user_id = ?
                """, teacher.academicArea(), nullable(teacher.biography()),
                nullable(teacher.contact()), teacher.userId()) != 1) {
            throw new DomainNotFoundException("El profesor no existe.");
        }
        return findById(teacher.userId())
                .orElseThrow(() -> new DomainNotFoundException("El profesor no existe."));
    }

    @Override
    public void assignOffering(long teacherId, long offeringId) {
        try {
            if (jdbc.update("UPDATE course_offering SET teacher_user_id = ? WHERE id = ?",
                    teacherId, offeringId) != 1) {
                throw new DomainNotFoundException("La oferta académica no existe.");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new DomainConflictException("No se pudo asignar la oferta académica.");
        }
    }

    @Override
    public TeacherPage findPage(TeacherFilter filter, UserAccount user) {
        StringBuilder where = new StringBuilder(" WHERE u.role = 'teacher'");
        Map<String, Object> values = new HashMap<>();
        if (!filter.query().isBlank()) {
            where.append(" AND (LOWER(u.full_name) LIKE :query OR LOWER(tp.academic_area) LIKE :query)");
            values.put("query", "%" + filter.query().toLowerCase() + "%");
        }
        if (filter.facultyId() != null) {
            where.append("""
                     AND EXISTS (SELECT 1 FROM course_offering co
                                  WHERE co.teacher_user_id = u.id AND co.faculty_id = :facultyId)
                    """);
            values.put("facultyId", filter.facultyId());
        }
        if (filter.subjectId() != null) {
            where.append("""
                     AND EXISTS (SELECT 1 FROM course_offering co
                                  WHERE co.teacher_user_id = u.id AND co.subject_id = :subjectId)
                    """);
            values.put("subjectId", filter.subjectId());
        }
        if (filter.mineOnly() && user.role().name().equals("STUDENT")) {
            where.append("""
                     AND EXISTS (SELECT 1 FROM course_offering co
                                  WHERE co.teacher_user_id = u.id
                                    AND co.student_group_id =
                                        (SELECT active_group_id FROM student_profile WHERE user_id = :studentId))
                    """);
            values.put("studentId", user.id());
        }
        long total = namedJdbc.queryForObject("""
                SELECT COUNT(*) FROM app_user u JOIN teacher_profile tp ON tp.user_id = u.id
                """ + where, values, Long.class);
        values.put("limit", filter.size());
        values.put("offset", (filter.page() - 1) * filter.size());
        List<TeacherListItem> items = namedJdbc.query("""
                SELECT u.id, u.full_name, u.email, tp.academic_area, u.active,
                       (SELECT COUNT(DISTINCT co.student_group_id) FROM course_offering co
                         WHERE co.teacher_user_id = u.id) group_count
                  FROM app_user u
                  JOIN teacher_profile tp ON tp.user_id = u.id
                """ + where + " ORDER BY u.full_name LIMIT :limit OFFSET :offset",
                values, (rs, row) -> new TeacherListItem(rs.getLong("id"),
                        rs.getString("full_name"), rs.getString("email"),
                        rs.getString("academic_area"), rs.getBoolean("active"),
                        subjectsFor(rs.getLong("id")), rs.getLong("group_count")));
        return new TeacherPage(items, total, filter.page(), filter.size());
    }

    @Override
    public Optional<TeacherDetails> findDetails(long teacherId) {
        return jdbc.query("""
                SELECT u.id, u.full_name, u.email, tp.academic_area,
                       COALESCE(tp.biography, '') biography,
                       COALESCE(tp.contact, '') contact, u.active
                  FROM app_user u
                  JOIN teacher_profile tp ON tp.user_id = u.id
                 WHERE u.id = ? AND u.role = 'teacher'
                """, (rs, row) -> new TeacherDetails(rs.getLong("id"),
                rs.getString("full_name"), rs.getString("email"),
                rs.getString("academic_area"), rs.getString("biography"),
                rs.getString("contact"), rs.getBoolean("active"), assignments(teacherId)), teacherId)
                .stream().findFirst();
    }

    @Override
    public List<FilterOption> facultyOptions() {
        return jdbc.query("SELECT id, acronym FROM faculty WHERE active = TRUE ORDER BY acronym",
                (rs, row) -> new FilterOption(rs.getLong("id"), rs.getString("acronym")));
    }

    @Override
    public List<FilterOption> subjectOptions() {
        return jdbc.query("SELECT id, name FROM subject WHERE active = TRUE ORDER BY name",
                (rs, row) -> new FilterOption(rs.getLong("id"), rs.getString("name")));
    }

    @Override
    public List<OfferingOption> offeringOptions() {
        return jdbc.query("""
                SELECT co.id, co.teacher_user_id, s.name subject_name, f.acronym faculty,
                       sg.label group_label, ap.name period
                  FROM course_offering co
                  JOIN subject s ON s.id = co.subject_id
                  JOIN faculty f ON f.id = co.faculty_id
                  JOIN student_group sg ON sg.id = co.student_group_id
                  JOIN academic_period ap ON ap.id = co.academic_period_id
                 ORDER BY ap.start_date DESC, f.acronym, sg.label, s.name
                """, (rs, row) -> new OfferingOption(rs.getLong("id"),
                rs.getString("subject_name") + " · " + rs.getString("faculty") + " · Grupo "
                        + rs.getString("group_label") + " · " + rs.getString("period"),
                rs.getLong("teacher_user_id")));
    }

    private List<Assignment> assignments(long teacherId) {
        return jdbc.query("""
                SELECT co.id, s.name subject_name, f.acronym faculty, sg.label group_label,
                       ap.name period,
                       (SELECT COUNT(*) FROM student_profile sp
                         WHERE sp.active_group_id = co.student_group_id) students
                  FROM course_offering co
                  JOIN subject s ON s.id = co.subject_id
                  JOIN faculty f ON f.id = co.faculty_id
                  JOIN student_group sg ON sg.id = co.student_group_id
                  JOIN academic_period ap ON ap.id = co.academic_period_id
                 WHERE co.teacher_user_id = ?
                 ORDER BY ap.start_date DESC, f.acronym, sg.label, s.name
                """, (rs, row) -> new Assignment(rs.getLong("id"), rs.getString("subject_name"),
                rs.getString("faculty"), rs.getString("group_label"), rs.getString("period"),
                rs.getInt("students")), teacherId);
    }

    private String subjectsFor(long teacherId) {
        return String.join(", ", jdbc.query("""
                SELECT DISTINCT s.name
                  FROM course_offering co JOIN subject s ON s.id = co.subject_id
                 WHERE co.teacher_user_id = ? ORDER BY s.name
                """, (rs, row) -> rs.getString("name"), teacherId));
    }

    private String nullable(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
