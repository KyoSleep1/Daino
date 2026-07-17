package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.normalizeName;
import static com.daino.app.service.ValidationUtils.requireText;
import static com.daino.app.service.ValidationUtils.validateFullName;
import static com.daino.app.service.ValidationUtils.validateInstitutionalEmail;
import static com.daino.app.service.ValidationUtils.validateStrongPassword;
import static com.daino.app.service.JdbcInsertHelper.insert;
import static com.daino.app.service.JdbcInsertHelper.nullableText;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.model.CourseOffering;
import com.daino.app.model.Enrollment;
import com.daino.app.model.Role;
import com.daino.app.model.StudentGroup;
import com.daino.app.model.TeacherProfile;
import com.daino.app.model.User;

@Service
public class UserService {
    private static final String USER_SELECT = """
            SELECT u.id, u.full_name, u.email, u.password_hash, u.role, u.active,
                   sp.student_number, f.name career, sg.term_number, tp.academic_area
              FROM app_user u
              LEFT JOIN student_profile sp ON sp.user_id=u.id
              LEFT JOIN faculty f ON f.id=sp.faculty_id
              LEFT JOIN student_group sg ON sg.id=sp.active_group_id
              LEFT JOIN teacher_profile tp ON tp.user_id=u.id
            """;

    private final JdbcTemplate jdbc;
    private final AcademicService academic;
    private final PasswordEncoder passwords;

    public UserService(JdbcTemplate jdbc, AcademicService academic, PasswordEncoder passwords) {
        this.jdbc = jdbc;
        this.academic = academic;
        this.passwords = passwords;
    }

    public List<User> users() {
        return jdbc.query(USER_SELECT, (rs, row) -> mapUser(rs));
    }

    public List<User> usersExcept(long userId) {
        return jdbc.query(USER_SELECT + " WHERE u.id <> ?", (rs, row) -> mapUser(rs), userId);
    }

    public User authenticatedUser(long id) {
        return requireUser(id);
    }

    @Transactional
    public User createUser(String rawName, String rawEmail, Role role, Long facultyId, Long groupId,
            String academy) {
        return createUser(rawName, rawEmail, role, facultyId, groupId, academy, "Temporary123");
    }

    @Transactional
    public User createUser(String rawName, String rawEmail, Role role, Long facultyId, Long groupId,
            String academy, String password) {
        validateFullName(rawName);
        validateStrongPassword(password);
        String email = role == Role.student ? validateStudentEmail(rawEmail)
                : validateInstitutionalEmail(rawEmail);
        if (findUserByEmail(email).isPresent()) {
            throw ApiException.conflict("Ya existe un usuario con ese correo.");
        }
        long id = insertUser(normalizeName(rawName), email, passwords.encode(password), role);
        createRoleProfile(id, role, email, facultyId, groupId, academy);
        return requireUser(id);
    }

    @Transactional
    public User updateUser(long id, String rawName, String rawEmail, Role requestedRole, Boolean active,
            Long facultyId, Long groupId, String academy, String password) {
        User user = requireUser(id);
        Role role = requestedRole == null ? user.getRole() : requestedRole;
        if (role != user.getRole()) {
            throw ApiException.badRequest(
                    "Cambiar el rol requiere crear un usuario nuevo para preservar sus relaciones.");
        }
        validateFullName(rawName);
        String email = role == Role.student ? validateStudentEmail(rawEmail)
                : validateInstitutionalEmail(rawEmail);
        Optional<User> existing = findUserByEmail(email);
        if (existing.isPresent() && existing.get().getId() != id) {
            throw ApiException.conflict("Ya existe un usuario con ese correo.");
        }
        jdbc.update("""
                UPDATE app_user
                   SET full_name = ?, email = ?, active = ?, updated_at = CURRENT_TIMESTAMP
                 WHERE id = ?
                """, normalizeName(rawName), email, active == null ? user.isActive() : active, id);
        if (password != null && !password.isBlank()) {
            validateStrongPassword(password);
            jdbc.update("""
                    UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
                    """, passwords.encode(password), id);
        }
        if (role == Role.student && groupId != null) {
            assignStudentGroup(id, facultyId, groupId);
        }
        if (role == Role.teacher && academy != null) {
            jdbc.update("UPDATE teacher_profile SET academic_area = ? WHERE user_id = ?",
                    requireText(academy, "El area academica es obligatoria."), id);
        }
        return requireUser(id);
    }

    @Transactional
    public void deleteUser(long id) {
        jdbc.update("DELETE FROM app_user WHERE id = ?", requireUser(id).getId());
    }

    @Transactional
    public User updateProfile(long userId, String rawName) {
        requireUser(userId);
        validateFullName(rawName);
        jdbc.update("""
                UPDATE app_user SET full_name=?, updated_at=CURRENT_TIMESTAMP WHERE id=?
                """, normalizeName(rawName), userId);
        return requireUser(userId);
    }

    @Transactional
    public User changePassword(long userId, String currentPassword, String newPassword,
            String confirmPassword) {
        User user = requireUser(userId);
        if (!passwords.matches(currentPassword, user.getPassword())) {
            throw ApiException.badRequest("La contraseña actual no es correcta.");
        }
        validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        updatePassword(userId, newPassword);
        return requireUser(userId);
    }

    @Transactional
    public Enrollment updateStudentGroup(long studentId, long facultyId, long groupId) {
        requireUserRole(studentId, Role.student);
        assignStudentGroup(studentId, facultyId, groupId);
        return academic.enrollmentsForStudent(studentId).getFirst();
    }

    public List<TeacherProfile> teachers() {
        return jdbc.query(USER_SELECT + " WHERE u.role = 'teacher'", (rs, row) -> mapUser(rs)).stream()
                .map(this::teacherProfileFor)
                .toList();
    }

    public List<TeacherProfile> filterTeachers(String subject, String faculty, boolean mineOnly,
            Long studentId) {
        if (!mineOnly || studentId == null) {
            return teachers();
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (CourseOffering offering : academic.courseOfferings(Role.student, studentId, null, null,
                null, null, null)) {
            ids.add(offering.getTeacherId());
        }
        return teachers().stream().filter(teacher -> ids.contains(teacher.getId())).toList();
    }

    public TeacherProfile teacher(long id) {
        return teacherProfileFor(requireUserRole(id, Role.teacher));
    }

    @Transactional
    public TeacherProfile updateTeacher(long id, String rawName, String academy, String biography,
            String contact, List<Long> offeringIds) {
        requireUserRole(id, Role.teacher);
        validateFullName(rawName);
        jdbc.update("""
                UPDATE app_user SET full_name=?, updated_at=CURRENT_TIMESTAMP WHERE id=?
                """, normalizeName(rawName), id);
        jdbc.update("""
                UPDATE teacher_profile SET academic_area=?, biography=?, contact=? WHERE user_id=?
                """, requireText(academy, "El area academica es obligatoria."), nullableText(biography),
                nullableText(contact), id);
        if (offeringIds != null) {
            for (Long offeringId : offeringIds) {
                academic.requireOffering(offeringId);
                jdbc.update("UPDATE course_offering SET teacher_user_id=? WHERE id=?", id, offeringId);
            }
        }
        return teacher(id);
    }

    User requireUser(long id) {
        return jdbc.query(USER_SELECT + " WHERE u.id=?", (rs, row) -> mapUser(rs), id).stream()
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("El usuario no existe."));
    }

    User requireUserRole(long id, Role role) {
        User user = requireUser(id);
        if (user.getRole() != role) {
            throw ApiException.badRequest("El usuario no tiene el rol requerido.");
        }
        return user;
    }

    public Optional<User> findUserByEmail(String email) {
        return jdbc.query(USER_SELECT + " WHERE LOWER(u.email)=LOWER(?)", (rs, row) -> mapUser(rs), email)
                .stream().findFirst();
    }

    long insertUser(String name, String email, String passwordHash, Role role) {
        return insert(jdbc,
                "INSERT INTO app_user (full_name, email, password_hash, role) VALUES (?, ?, ?, ?)",
                name, email, passwordHash, role.name());
    }

    void createStudentProfile(long userId, String studentNumber, long facultyId, long groupId) {
        jdbc.update("""
                INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id)
                VALUES (?, ?, ?, ?)
                """, userId, studentNumber, facultyId, groupId);
    }

    String encodePassword(String password) {
        return passwords.encode(password);
    }

    boolean passwordMatches(String rawPassword, String encodedPassword) {
        return passwords.matches(rawPassword, encodedPassword);
    }

    void updatePassword(long userId, String newPassword) {
        jdbc.update("""
                UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
                """, passwords.encode(newPassword), userId);
    }

    private void createRoleProfile(long id, Role role, String email, Long facultyId, Long groupId,
            String academy) {
        if (role == Role.student) {
            if (facultyId == null || groupId == null) {
                throw ApiException.badRequest("Un alumno requiere faculty y grupo.");
            }
            StudentGroup group = academic.requireStudentGroup(groupId);
            if (group.getFacultyId() != facultyId) {
                throw ApiException.badRequest("El grupo no pertenece a la faculty.");
            }
            createStudentProfile(id, email.substring(0, email.indexOf('@')), facultyId, groupId);
        } else if (role == Role.teacher) {
            jdbc.update("INSERT INTO teacher_profile (user_id, academic_area) VALUES (?, ?)", id,
                    requireText(academy == null ? "General" : academy,
                            "El area academica es obligatoria."));
        } else {
            jdbc.update("INSERT INTO admin_profile (user_id) VALUES (?)", id);
        }
    }

    private void assignStudentGroup(long studentId, Long facultyId, long groupId) {
        StudentGroup group = academic.requireStudentGroup(groupId);
        long targetFaculty = facultyId == null
                ? jdbc.queryForObject("SELECT faculty_id FROM student_profile WHERE user_id=?", Long.class,
                        studentId)
                : facultyId;
        if (group.getFacultyId() != targetFaculty) {
            throw ApiException.badRequest("El grupo no pertenece a la faculty seleccionada.");
        }
        jdbc.update("UPDATE student_profile SET faculty_id=?, active_group_id=? WHERE user_id=?",
                targetFaculty, groupId, studentId);
    }

    private TeacherProfile teacherProfileFor(User user) {
        List<CourseOffering> offerings = academic.courseOfferings(Role.admin, user.getId(), null, null,
                null, null, user.getId());
        return new TeacherProfile(user.getId(), user.getName(), user.getEmail(), user.getAcademy(),
                offerings.stream().map(CourseOffering::getFaculty).distinct().toList(),
                offerings.stream().map(CourseOffering::getSubject).distinct().toList(),
                jdbc.queryForObject("SELECT COALESCE(biography, '') FROM teacher_profile WHERE user_id=?",
                        String.class, user.getId()),
                jdbc.queryForObject("SELECT COALESCE(contact, '') FROM teacher_profile WHERE user_id=?",
                        String.class, user.getId()),
                user.isActive());
    }

    private String validateStudentEmail(String rawEmail) {
        String email = validateInstitutionalEmail(rawEmail);
        String localPart = email.substring(0, email.indexOf('@'));
        if (!localPart.matches("[0-9]+")) {
            throw ApiException.badRequest(
                    "Para alumnos, el correo debe usar una matricula numerica antes de @upsin.edu.mx.");
        }
        return email;
    }

    private User mapUser(java.sql.ResultSet rs) throws java.sql.SQLException {
        Integer term = (Integer) rs.getObject("term_number");
        return new User(rs.getLong("id"), rs.getString("full_name"), rs.getString("email"),
                rs.getString("password_hash"), Role.parse(rs.getString("role")),
                rs.getString("student_number"), rs.getString("career"), term,
                rs.getString("academic_area"), rs.getBoolean("active"));
    }
}
