package com.daino.app.infrastructure.persistence.jdbc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.daino.app.application.subject.SubjectQueryRepository;
import com.daino.app.domain.user.UserAccount;

@Repository
public class JdbcSubjectQueryRepository implements SubjectQueryRepository {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public JdbcSubjectQueryRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    @Override
    public SubjectPage findPage(SubjectFilter filter, UserAccount user) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        Map<String, Object> values = new HashMap<>();
        if (!filter.query().isBlank()) {
            where.append(" AND (LOWER(s.name) LIKE :query OR LOWER(COALESCE(s.code, '')) LIKE :query)");
            values.put("query", "%" + filter.query().toLowerCase() + "%");
        }
        if (filter.facultyId() != null) {
            where.append("""
                     AND EXISTS (SELECT 1 FROM course_offering faculty_offering
                                  WHERE faculty_offering.subject_id = s.id
                                    AND faculty_offering.faculty_id = :facultyId)
                    """);
            values.put("facultyId", filter.facultyId());
        }
        appendMineFilter(where, values, filter.mineOnly(), user);

        long total = namedJdbc.queryForObject("SELECT COUNT(*) FROM subject s" + where,
                values, Long.class);
        values.put("limit", filter.size());
        values.put("offset", (filter.page() - 1) * filter.size());
        List<SubjectListItem> items = namedJdbc.query("""
                SELECT s.id, s.name, COALESCE(s.code, '') code, s.credits,
                       COALESCE(s.description, '') description, s.active,
                       (SELECT COUNT(*) FROM course_offering co WHERE co.subject_id = s.id) offering_count
                  FROM subject s
                """ + where + " ORDER BY s.name LIMIT :limit OFFSET :offset",
                values, (rs, row) -> new SubjectListItem(rs.getLong("id"), rs.getString("name"),
                        rs.getString("code"), rs.getInt("credits"), rs.getString("description"),
                        rs.getBoolean("active"), rs.getLong("offering_count")));
        return new SubjectPage(items, total, filter.page(), filter.size());
    }

    @Override
    public Optional<SubjectDetails> findDetails(long subjectId) {
        return jdbc.query("""
                SELECT id, name, COALESCE(code, '') code, credits,
                       COALESCE(description, '') description, active
                  FROM subject WHERE id = ?
                """, (rs, row) -> new SubjectDetails(rs.getLong("id"), rs.getString("name"),
                rs.getString("code"), rs.getInt("credits"), rs.getString("description"),
                rs.getBoolean("active"), offerings(subjectId)), subjectId).stream().findFirst();
    }

    @Override
    public List<FacultyOption> faculties() {
        return jdbc.query("""
                SELECT id, name, acronym FROM faculty WHERE active = TRUE ORDER BY acronym
                """, (rs, row) -> new FacultyOption(rs.getLong("id"), rs.getString("name"),
                rs.getString("acronym")));
    }

    private List<OfferingDetails> offerings(long subjectId) {
        return jdbc.query("""
                SELECT co.id, f.acronym faculty, sg.label group_label, ap.name period,
                       u.full_name teacher, co.active
                  FROM course_offering co
                  JOIN faculty f ON f.id = co.faculty_id
                  JOIN student_group sg ON sg.id = co.student_group_id
                  JOIN academic_period ap ON ap.id = co.academic_period_id
                  JOIN app_user u ON u.id = co.teacher_user_id
                 WHERE co.subject_id = ?
                 ORDER BY ap.start_date DESC, f.acronym, sg.label
                """, (rs, row) -> new OfferingDetails(rs.getLong("id"), rs.getString("faculty"),
                rs.getString("group_label"), rs.getString("period"), rs.getString("teacher"),
                rs.getBoolean("active")), subjectId);
    }

    private void appendMineFilter(StringBuilder where, Map<String, Object> values, boolean mineOnly,
            UserAccount user) {
        if (!mineOnly) {
            return;
        }
        values.put("userId", user.id());
        switch (user.role()) {
            case TEACHER -> where.append("""
                     AND EXISTS (SELECT 1 FROM course_offering mine
                                  WHERE mine.subject_id = s.id AND mine.teacher_user_id = :userId)
                    """);
            case STUDENT -> where.append("""
                     AND EXISTS (SELECT 1 FROM course_offering mine
                                  WHERE mine.subject_id = s.id
                                    AND mine.student_group_id =
                                        (SELECT active_group_id FROM student_profile WHERE user_id = :userId))
                    """);
            case ADMIN -> {
                // Administrators already have access to the complete catalog.
            }
        }
    }
}
