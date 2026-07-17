package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.JdbcInsertHelper.insert;
import static com.daino.app.service.JdbcInsertHelper.nullableText;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.domain.DomainException;
import com.daino.app.domain.academic.SubjectCode;
import com.daino.app.domain.academic.SubjectRepository;
import com.daino.app.model.AcademicPeriod;
import com.daino.app.model.CourseOffering;
import com.daino.app.model.Enrollment;
import com.daino.app.model.Faculty;
import com.daino.app.model.Role;
import com.daino.app.model.StudentGroup;
import com.daino.app.model.Subject;

@Service
public class AcademicService {
    private static final String OFFERING_SELECT = """
            SELECT co.id, co.faculty_id, f.acronym faculty, co.student_group_id, sg.label group_label,
                   co.academic_period_id, ap.name period, co.subject_id, s.name subject,
                   COALESCE(s.code, '') subject_code, co.teacher_user_id, u.full_name teacher, co.active,
                   (SELECT COUNT(*) FROM student_profile sp WHERE sp.active_group_id=co.student_group_id) students
              FROM course_offering co
              JOIN faculty f ON f.id=co.faculty_id
              JOIN student_group sg ON sg.id=co.student_group_id
              JOIN academic_period ap ON ap.id=co.academic_period_id
              JOIN subject s ON s.id=co.subject_id
              JOIN app_user u ON u.id=co.teacher_user_id
            """;
    private static final String ENROLLMENT_SELECT = """
            SELECT sp.user_id, sp.active_group_id, sp.faculty_id, f.name career,
                   sg.label group_label, sg.term_number
              FROM student_profile sp
              JOIN faculty f ON f.id=sp.faculty_id
              JOIN student_group sg ON sg.id=sp.active_group_id
            """;

    private final JdbcTemplate jdbc;
    private final SubjectRepository subjectRepository;

    public AcademicService(JdbcTemplate jdbc, SubjectRepository subjectRepository) {
        this.jdbc = jdbc;
        this.subjectRepository = subjectRepository;
    }

    public List<Faculty> faculties() {
        return jdbc.query("SELECT id, name, acronym, active FROM faculty ORDER BY acronym",
                (rs, row) -> new Faculty(rs.getLong("id"), rs.getString("name"),
                        rs.getString("acronym"), rs.getBoolean("active")));
    }

    public List<StudentGroup> studentGroups() {
        return studentGroups(null);
    }

    public List<StudentGroup> studentGroups(Long facultyId) {
        String sql = "SELECT id, faculty_id, label, section_number, term_number, active FROM student_group"
                + (facultyId == null ? "" : " WHERE faculty_id = ?")
                + " ORDER BY faculty_id, term_number, section_number";
        return facultyId == null
                ? jdbc.query(sql, (rs, row) -> mapStudentGroup(rs))
                : jdbc.query(sql, (rs, row) -> mapStudentGroup(rs), facultyId);
    }

    public List<AcademicPeriod> academicPeriods() {
        return jdbc.query("""
                SELECT id, year_value, code, name, start_date, end_date, active
                  FROM academic_period
                 ORDER BY start_date DESC
                """, (rs, row) -> new AcademicPeriod(rs.getLong("id"), rs.getInt("year_value"),
                rs.getString("code"), rs.getString("name"), rs.getObject("start_date", LocalDate.class),
                rs.getObject("end_date", LocalDate.class), rs.getBoolean("active")));
    }

    @Transactional
    public List<AcademicPeriod> generateAcademicPeriods(int year) {
        if (year < 2020 || year > 2100) {
            throw ApiException.badRequest("El año no es válido.");
        }
        insertPeriodIfMissing(year, "JAN_APR", "January - April " + year,
                LocalDate.of(year, 1, 7), LocalDate.of(year, 4, 30));
        insertPeriodIfMissing(year, "MAY_AUG", "May - August " + year,
                LocalDate.of(year, 5, 4), LocalDate.of(year, 8, 28));
        insertPeriodIfMissing(year, "SEP_DEC", "September - December " + year,
                LocalDate.of(year, 9, 2), LocalDate.of(year, 12, 19));
        return academicPeriods().stream().filter(period -> period.getYear() == year).toList();
    }

    public AcademicPeriod currentAcademicPeriod() {
        LocalDate today = LocalDate.now();
        List<AcademicPeriod> periods = academicPeriods();
        return periods.stream()
                .filter(period -> !today.isBefore(period.getStartDate()) && !today.isAfter(period.getEndDate()))
                .findFirst()
                .orElseGet(() -> periods.stream()
                        .filter(period -> !period.getStartDate().isBefore(today))
                        .min(Comparator.comparing(AcademicPeriod::getStartDate))
                        .orElseGet(() -> periods.stream()
                                .max(Comparator.comparing(AcademicPeriod::getEndDate))
                                .orElseThrow(() -> ApiException.badRequest(
                                        "No hay periodos académicos configurados."))));
    }

    public List<Subject> subjects() {
        return subjectRepository.findAll().stream().map(this::toLegacySubject).toList();
    }

    public List<CourseOffering> courseOfferings(Role role, long userId, Long facultyId, Long groupId,
            Long periodId, Long subjectId, Long teacherId) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> values = new ArrayList<>();
        if (role == Role.teacher) {
            where.append(" AND co.teacher_user_id = ?");
            values.add(userId);
        }
        if (role == Role.student) {
            where.append(" AND co.student_group_id = (SELECT active_group_id FROM student_profile WHERE user_id = ?)")
                    .append(" AND co.academic_period_id = ?");
            values.add(userId);
            values.add(currentAcademicPeriod().getId());
        }
        appendFilter(where, values, "co.faculty_id", facultyId);
        appendFilter(where, values, "co.student_group_id", groupId);
        appendFilter(where, values, "co.academic_period_id", periodId);
        appendFilter(where, values, "co.subject_id", subjectId);
        appendFilter(where, values, "co.teacher_user_id", teacherId);
        return jdbc.query(OFFERING_SELECT + where
                + " ORDER BY ap.start_date DESC, sg.label, s.name", (rs, row) -> mapOffering(rs),
                values.toArray());
    }

    public List<Enrollment> enrollments() {
        return jdbc.query(ENROLLMENT_SELECT, (rs, row) -> mapEnrollment(rs));
    }

    public List<Enrollment> enrollmentsForStudent(long studentId) {
        return jdbc.query(ENROLLMENT_SELECT + " WHERE sp.user_id = ?", (rs, row) -> mapEnrollment(rs),
                studentId);
    }

    @Transactional
    public Subject createSubject(String name, String code, Integer credits, String description) {
        try {
            com.daino.app.domain.academic.Subject subject =
                    com.daino.app.domain.academic.Subject.create(name, subjectCode(code),
                            credits == null ? 0 : credits, description);
            return toLegacySubject(subjectRepository.save(subject));
        } catch (DomainException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }

    @Transactional
    public Subject updateSubject(long id, String name, String code, Integer credits, String description,
            Boolean active) {
        try {
            com.daino.app.domain.academic.Subject current = requireDomainSubject(id);
            com.daino.app.domain.academic.Subject updated = current.update(
                    name == null ? current.name() : name,
                    code == null ? current.code() : subjectCode(code),
                    credits == null ? current.credits() : credits,
                    description == null ? current.description() : description);
            if (active != null) {
                updated = active ? updated.activate() : updated.deactivate();
            }
            return toLegacySubject(subjectRepository.save(updated));
        } catch (DomainException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }

    @Transactional
    public void deleteSubject(long id) {
        requireDomainSubject(id);
        try {
            subjectRepository.deleteById(id);
        } catch (DomainException exception) {
            throw ApiException.conflict(exception.getMessage());
        }
    }

    @Transactional
    public CourseOffering createCourseOffering(long facultyId, long groupId, long periodId, long subjectId,
            long teacherId) {
        validateOfferingReferences(facultyId, groupId, periodId, subjectId, teacherId);
        try {
            long id = insert(jdbc, """
                    INSERT INTO course_offering
                        (faculty_id, student_group_id, academic_period_id, subject_id, teacher_user_id)
                    VALUES (?, ?, ?, ?, ?)
                    """, facultyId, groupId, periodId, subjectId, teacherId);
            return requireOffering(id);
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("Ya existe esta materia para el grupo y periodo seleccionados.");
        }
    }

    @Transactional
    public CourseOffering updateCourseOffering(long id, long facultyId, long groupId, long periodId,
            long subjectId, long teacherId, Boolean active) {
        CourseOffering current = requireOffering(id);
        validateOfferingReferences(facultyId, groupId, periodId, subjectId, teacherId);
        jdbc.update("""
                UPDATE course_offering
                   SET faculty_id=?, student_group_id=?, academic_period_id=?, subject_id=?,
                       teacher_user_id=?, active=?
                 WHERE id=?
                """, facultyId, groupId, periodId, subjectId, teacherId,
                active == null ? current.isActive() : active, id);
        return requireOffering(id);
    }

    @Transactional
    public void deleteCourseOffering(long id) {
        jdbc.update("DELETE FROM course_offering WHERE id = ?", requireOffering(id).getId());
    }

    @Transactional
    public Faculty createFaculty(String name, String acronym) {
        String cleanName = requireText(name, "El nombre de la faculty es obligatorio.");
        String cleanAcronym = requireText(acronym, "Las siglas son obligatorias.").toUpperCase(Locale.ROOT);
        long id = insert(jdbc, "INSERT INTO faculty (name, acronym) VALUES (?, ?)", cleanName, cleanAcronym);
        for (int section = 1; section <= 5; section++) {
            for (int term = 1; term <= 9; term++) {
                jdbc.update("""
                        INSERT INTO student_group (faculty_id, section_number, term_number, label)
                        VALUES (?, ?, ?, ?)
                        """, id, section, term, term + "-" + section);
            }
        }
        return requireFaculty(id);
    }

    @Transactional
    public Faculty updateFaculty(long id, String name, String acronym, Boolean active) {
        Faculty current = requireFaculty(id);
        jdbc.update("UPDATE faculty SET name=?, acronym=?, active=? WHERE id=?",
                name == null ? current.getName() : requireText(name, "El nombre es obligatorio."),
                acronym == null ? current.getAcronym()
                        : requireText(acronym, "Las siglas son obligatorias.").toUpperCase(Locale.ROOT),
                active == null ? current.isActive() : active, id);
        return requireFaculty(id);
    }

    @Transactional
    public void deleteFaculty(long id) {
        jdbc.update("DELETE FROM faculty WHERE id=?", requireFaculty(id).getId());
    }

    Faculty requireFaculty(long id) {
        return faculties().stream().filter(item -> item.getId() == id).findFirst()
                .orElseThrow(() -> ApiException.badRequest("La faculty no existe."));
    }

    StudentGroup requireStudentGroup(long id) {
        return studentGroups().stream().filter(item -> item.getId() == id).findFirst()
                .orElseThrow(() -> ApiException.badRequest("El grupo no existe."));
    }

    AcademicPeriod requirePeriod(long id) {
        return academicPeriods().stream().filter(item -> item.getId() == id).findFirst()
                .orElseThrow(() -> ApiException.badRequest("El periodo academico no existe."));
    }

    Subject requireSubject(long id) {
        return toLegacySubject(requireDomainSubject(id));
    }

    CourseOffering requireOffering(long id) {
        return jdbc.query(OFFERING_SELECT + " WHERE co.id=?", (rs, row) -> mapOffering(rs), id).stream()
                .findFirst().orElseThrow(() -> ApiException.badRequest("La oferta academica no existe."));
    }

    private void validateOfferingReferences(long facultyId, long groupId, long periodId, long subjectId,
            long teacherId) {
        if (requireStudentGroup(groupId).getFacultyId() != facultyId) {
            throw ApiException.badRequest("La faculty de la oferta debe coincidir con la del grupo.");
        }
        requirePeriod(periodId);
        requireSubject(subjectId);
        Integer teachers = jdbc.queryForObject(
                "SELECT COUNT(*) FROM app_user WHERE id=? AND role='teacher'", Integer.class, teacherId);
        if (teachers == null || teachers == 0) {
            throw ApiException.badRequest("El usuario no tiene el rol requerido.");
        }
    }

    private void insertPeriodIfMissing(int year, String code, String name, LocalDate start, LocalDate end) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM academic_period WHERE year_value=? AND code=?", Integer.class, year, code);
        if (count != null && count == 0) {
            jdbc.update("""
                    INSERT INTO academic_period (year_value, code, name, start_date, end_date)
                    VALUES (?, ?, ?, ?, ?)
                    """, year, code, name, start, end);
        }
    }

    private StudentGroup mapStudentGroup(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new StudentGroup(rs.getLong("id"), rs.getLong("faculty_id"), rs.getString("label"),
                rs.getInt("section_number"), rs.getInt("term_number"), rs.getBoolean("active"));
    }

    private CourseOffering mapOffering(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new CourseOffering(rs.getLong("id"), rs.getLong("faculty_id"), rs.getString("faculty"),
                rs.getLong("student_group_id"), rs.getString("group_label"),
                rs.getLong("academic_period_id"), rs.getString("period"), rs.getLong("subject_id"),
                rs.getString("subject"), rs.getString("subject_code"), rs.getLong("teacher_user_id"),
                rs.getString("teacher"), rs.getBoolean("active"), rs.getInt("students"));
    }

    private Enrollment mapEnrollment(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Enrollment(rs.getLong("user_id"), rs.getLong("active_group_id"),
                rs.getLong("faculty_id"), rs.getString("career"), rs.getString("group_label"),
                rs.getInt("term_number"));
    }

    private com.daino.app.domain.academic.Subject requireDomainSubject(long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> ApiException.badRequest("La materia no existe."));
    }

    private Subject toLegacySubject(com.daino.app.domain.academic.Subject subject) {
        return new Subject(subject.id(), subject.name(),
                subject.code() == null ? null : subject.code().value(), subject.credits(),
                subject.description(), subject.active());
    }

    private SubjectCode subjectCode(String value) {
        return value == null || value.isBlank() ? null : SubjectCode.of(value);
    }

    private void appendFilter(StringBuilder where, List<Object> values, String column, Long value) {
        if (value != null) {
            where.append(" AND ").append(column).append(" = ?");
            values.add(value);
        }
    }
}
