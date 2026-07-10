package com.daino.app.service;

import static com.daino.app.common.ValidationUtils.CAREERS;
import static com.daino.app.common.ValidationUtils.normalizeName;
import static com.daino.app.common.ValidationUtils.requireText;
import static com.daino.app.common.ValidationUtils.stripAccents;
import static com.daino.app.common.ValidationUtils.validateCareer;
import static com.daino.app.common.ValidationUtils.validateFullName;
import static com.daino.app.common.ValidationUtils.validateInstitutionalEmail;
import static com.daino.app.common.ValidationUtils.validateStrongPassword;
import static com.daino.app.common.ValidationUtils.validateVerificationCode;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.context.annotation.DependsOn;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.common.ApiException;
import com.daino.app.domain.CourseGroup;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.Faculty;
import com.daino.app.domain.GroupCalendar;
import com.daino.app.domain.NotificationItem;
import com.daino.app.domain.Role;
import com.daino.app.domain.ScheduleSlot;
import com.daino.app.domain.Subject;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.domain.User;
import com.daino.app.domain.UserNote;
import com.daino.app.store.OfficialCalendarPdfParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Application persistence boundary. All business state is read from and written
 * to MariaDB; this service deliberately has no in-memory fallback.
 */
@Service
@DependsOn("databaseSchema")
public class DainoDatabaseService {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final OfficialCalendarPdfParser calendarPdfParser = new OfficialCalendarPdfParser();

    public DainoDatabaseService(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public List<String> careers() {
        return CAREERS;
    }

    public List<User> users() {
        return jdbc.query(userSelect(""), (rs, rowNum) -> mapUser(rs));
    }

    public User authenticatedUser(long id) {
        return requireUser(id);
    }

    public List<Subject> subjects() {
        return jdbc.query("SELECT id_subject, subject_name, COALESCE(subject_code, subject_name) subject_code, career, semester, credits, description FROM subject ORDER BY id_subject",
                (rs, rowNum) -> mapSubject(rs));
    }

    public List<CourseGroup> groups() {
        return jdbc.query("""
                SELECT ts.id_taught, ts.id_subject, u.id_user teacher_user_id, ts.group_name,
                       COUNT(s.enrollment) students
                FROM taught_subjects ts
                LEFT JOIN teacher t ON t.id_teacher = ts.id_teacher
                LEFT JOIN app_user u ON u.id_user = t.id_user
                LEFT JOIN student s ON s.group_name = ts.group_name
                GROUP BY ts.id_taught, ts.id_subject, u.id_user, ts.group_name
                ORDER BY ts.id_taught
                """, (rs, rowNum) -> new CourseGroup(rs.getLong("id_taught"), rs.getLong("id_subject"),
                        nullableLong(rs, "teacher_user_id"), rs.getString("group_name"), rs.getInt("students")));
    }

    public List<Enrollment> enrollments() {
        return jdbc.query("""
                SELECT s.id_user, MIN(ts.id_taught) group_id, s.career
                FROM student s
                LEFT JOIN taught_subjects ts ON ts.group_name = s.group_name
                GROUP BY s.id_user, s.career
                ORDER BY s.id_user
                """, (rs, rowNum) -> new Enrollment(rs.getLong("id_user"), nullableLong(rs, "group_id"), rs.getString("career")));
    }

    public List<GroupCalendar> groupCalendars() {
        return jdbc.query("SELECT * FROM group_calendar ORDER BY group_id", (rs, rowNum) -> mapCalendar(rs));
    }

    public List<UserNote> notes() {
        return jdbc.query("SELECT * FROM user_note ORDER BY note_date, id", (rs, rowNum) -> mapNote(rs));
    }

    public List<Faculty> faculties() {
        return jdbc.query("SELECT id, name FROM faculty ORDER BY id", (rs, rowNum) -> new Faculty(rs.getLong("id"), rs.getString("name")));
    }

    public List<NotificationItem> notifications() {
        return notificationQuery("");
    }

    public List<NotificationItem> notificationsForUser(long userId) {
        requireUser(userId);
        return notificationQuery("WHERE n.id_user = ?", userId);
    }

    private List<NotificationItem> notificationQuery(String where, Object... values) {
        return jdbc.query("""
                SELECT n.id_noti, n.noti_type, COALESCE(a.full_name, 'Sistema DAINO') sender,
                       n.title, n.message, n.is_read, n.sent_at
                FROM notification n
                LEFT JOIN administrator a ON a.id_admin = n.id_admin
                """ + where + " ORDER BY n.id_noti DESC", (rs, rowNum) -> new NotificationItem(rs.getLong("id_noti"), rs.getString("noti_type"),
                        rs.getString("sender"), rs.getString("title"), rs.getString("message"), "",
                        isRead(rs.getString("is_read")), rs.getObject("sent_at", LocalDate.class)), values);
    }

    public List<TeacherProfile> teachers() {
        return jdbc.query(userSelect("WHERE u.role = 'teacher'"), (rs, rowNum) -> mapUser(rs)).stream()
                .map(this::teacherProfileFor)
                .toList();
    }

    public User login(String rawEmail, String password) {
        String email = validateInstitutionalEmail(rawEmail);
        User user = findUserByEmail(email).orElseThrow(() -> ApiException.badRequest("Correo o contraseña incorrectos."));
        if (!passwordMatches(password, user.password())) {
            throw ApiException.badRequest("Correo o contraseña incorrectos.");
        }
        if (!user.active()) {
            throw ApiException.forbidden("La cuenta está inactiva.");
        }
        return user;
    }

    @Transactional
    public User startRegistration(String rawName, String rawEmail, String password, String confirmPassword, Long groupId) {
        validateFullName(rawName);
        String name = normalizeName(rawName);
        String email = validateInstitutionalEmail(rawEmail);
        validateStrongPassword(password);
        if (!Objects.equals(password, confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        requireGroup(requireGroupId(groupId));
        ensureEmailAvailable(email, null);
        jdbc.update("DELETE FROM pending_registration WHERE email = ?", email);
        jdbc.update("INSERT INTO pending_registration(full_name, email, password_hash, group_id) VALUES (?, ?, ?, ?)",
                name, email, passwords.encode(password), groupId);
        return new User(0, name, email, "", Role.student, null, "", null, null, true);
    }

    @Transactional
    public User verifyRegistration(String rawEmail, String code) {
        String email = validateInstitutionalEmail(rawEmail);
        validateVerificationCode(code);
        PendingRegistration pending = jdbc.query("SELECT full_name, email, password_hash, group_id FROM pending_registration WHERE email = ?",
                (rs, rowNum) -> new PendingRegistration(rs.getString("full_name"), rs.getString("email"),
                        rs.getString("password_hash"), rs.getLong("group_id")), email)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("No hay un registro pendiente para ese correo."));
        ensureEmailAvailable(email, null);
        CourseGroup group = requireGroup(pending.groupId());
        Subject subject = requireSubject(group.subjectId());
        long userId = insertUser(pending.name(), pending.email(), pending.passwordHash(), Role.student);
        long enrollment = nextEnrollment();
        jdbc.update("INSERT INTO student(enrollment, full_name, email, group_name, career, semester, id_user) VALUES (?, ?, ?, ?, ?, ?, ?)",
                enrollment, pending.name(), pending.email(), group.group(), subject.career(), termLabel(subject.term()), userId);
        ensureStudentSubject(enrollment, subject.id());
        jdbc.update("DELETE FROM pending_registration WHERE email = ?", email);
        return requireUser(userId);
    }

    @Transactional
    public User resetPassword(String rawEmail, String code, String newPassword, String confirmPassword) {
        String email = validateInstitutionalEmail(rawEmail);
        validateVerificationCode(code);
        validateStrongPassword(newPassword);
        if (!Objects.equals(newPassword, confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        User user = findUserByEmail(email).orElseThrow(() -> ApiException.notFound("No existe una cuenta con ese correo."));
        jdbc.update("UPDATE app_user SET password = ? WHERE id_user = ?", passwords.encode(newPassword), user.id());
        return requireUser(user.id());
    }

    @Transactional
    public User createUser(String rawName, String rawEmail, Role role) {
        validateFullName(rawName);
        String name = normalizeName(rawName);
        String email = validateInstitutionalEmail(rawEmail);
        ensureEmailAvailable(email, null);
        long userId = insertUser(name, email, passwords.encode("Temporal123"), role);
        if (role == Role.student) {
            jdbc.update("INSERT INTO student(enrollment, full_name, email, group_name, career, semester, id_user) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    nextEnrollment(), name, email, "", "", null, userId);
        } else if (role == Role.teacher) {
            jdbc.update("INSERT INTO teacher(full_name, email, academic_area, biography, contact, profile_picture, id_user) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    name, email, "Sin academia", "", "", "", userId);
        }
        return requireUser(userId);
    }

    @Transactional
    public User updateUser(long id, String rawName, String rawEmail, Role requestedRole, Boolean active) {
        User current = requireUser(id);
        validateFullName(rawName);
        String name = normalizeName(rawName);
        String email = validateInstitutionalEmail(rawEmail);
        ensureEmailAvailable(email, id);
        Role targetRole = requestedRole == null ? current.role() : requestedRole;
        migrateUserRole(current, targetRole, name, email);
        jdbc.update("UPDATE app_user SET full_name = ?, email = ?, role = ?, active = ? WHERE id_user = ?", name, email,
                targetRole.name(), active == null ? current.active() : active, id);
        jdbc.update("UPDATE student SET full_name = ?, email = ? WHERE id_user = ?", name, email, id);
        jdbc.update("UPDATE teacher SET full_name = ?, email = ? WHERE id_user = ?", name, email, id);
        return requireUser(id);
    }

    @Transactional
    public void deleteUser(long id) {
        requireUser(id);
        jdbc.update("DELETE FROM app_user WHERE id_user = ?", id);
    }

    public User updateProfile(long userId, String rawName, String rawEmail) {
        return updateUser(userId, rawName, rawEmail, null, null);
    }

    @Transactional
    public User changePassword(long userId, String currentPassword, String newPassword, String confirmPassword) {
        User current = requireUser(userId);
        if (!passwordMatches(currentPassword, current.password())) {
            throw ApiException.badRequest("La contraseña actual no es correcta.");
        }
        validateStrongPassword(newPassword);
        if (!Objects.equals(newPassword, confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        jdbc.update("UPDATE app_user SET password = ? WHERE id_user = ?", passwords.encode(newPassword), userId);
        return requireUser(userId);
    }

    public List<Subject> filterSubjects(String career, boolean mineOnly, Long studentId) {
        if (!mineOnly) {
            return subjects().stream().filter(subject -> career == null || career.isBlank() || subject.career().equals(career)).toList();
        }
        long userId = requireStudentId(studentId);
        Set<Long> ids = enrolledSubjectIds(userId);
        return subjects().stream().filter(subject -> ids.contains(subject.id()))
                .filter(subject -> career == null || career.isBlank() || subject.career().equals(career)).toList();
    }

    @Transactional
    public Subject createSubject(String name, String code, String career, Integer term, Integer credits, String description) {
        String subjectName = requireText(name, "El nombre de la materia es obligatorio.");
        String subjectCode = requireText(code, "La clave de la materia es obligatoria.").toUpperCase();
        String validatedCareer = validateCareer(career);
        int subjectTerm = validateTerm(term);
        int subjectCredits = credits == null ? 6 : validatePositive(credits, "Los créditos deben ser mayores a 0.");
        long id = insert("INSERT INTO subject(subject_name, subject_code, description, career, semester, credits) VALUES (?, ?, ?, ?, ?, ?)",
                subjectName, subjectCode, description == null ? "" : description.trim(), validatedCareer, termLabel(subjectTerm), subjectCredits);
        return requireSubject(id);
    }

    @Transactional
    public Subject updateSubject(long id, String name, String code, String career, Integer term, Integer credits, String description) {
        Subject current = requireSubject(id);
        String subjectName = name == null ? current.name() : requireText(name, "El nombre de la materia es obligatorio.");
        String subjectCode = code == null ? current.code() : requireText(code, "La clave de la materia es obligatoria.").toUpperCase();
        String newCareer = career == null || career.isBlank() ? current.career() : validateCareer(career);
        int subjectTerm = term == null ? current.term() : validateTerm(term);
        int newCredits = credits == null ? current.credits() : validatePositive(credits, "Los créditos deben ser mayores a 0.");
        jdbc.update("UPDATE subject SET subject_name = ?, subject_code = ?, career = ?, semester = ?, credits = ?, description = ? WHERE id_subject = ?",
                subjectName, subjectCode, newCareer, termLabel(subjectTerm), newCredits, description == null ? current.description() : description.trim(), id);
        return requireSubject(id);
    }

    @Transactional
    public void deleteSubject(long id) {
        requireSubject(id);
        jdbc.update("DELETE FROM subject WHERE id_subject = ?", id);
    }

    public List<TeacherProfile> filterTeachers(String subject, String career, boolean mineOnly, Long studentId) {
        Set<Long> mine = mineOnly ? enrolledTeacherIds(requireStudentId(studentId)) : Set.of();
        return teachers().stream()
                .filter(teacher -> subject == null || subject.isBlank() || teacher.subjects().contains(subject))
                .filter(teacher -> career == null || career.isBlank() || teacher.careers().contains(career))
                .filter(teacher -> !mineOnly || mine.contains(teacher.id()))
                .toList();
    }

    @Transactional
    public TeacherProfile updateTeacher(long id, String rawName, String rawEmail, String academy, String bio, String phone) {
        User user = requireUser(id);
        if (user.role() != Role.teacher) {
            throw ApiException.badRequest("El usuario no es profesor.");
        }
        updateUser(id, rawName, rawEmail, Role.teacher, user.active());
        jdbc.update("UPDATE teacher SET academic_area = ?, biography = ?, contact = ? WHERE id_user = ?",
                requireText(academy, "La academia es obligatoria."), bio == null ? "" : bio.trim(), phone == null ? "" : phone.trim(), id);
        return teacherProfileFor(requireUser(id));
    }

    @Transactional
    public TeacherProfile createTeacher(String rawName, String rawEmail, String academy) {
        User user = createUser(rawName, rawEmail, Role.teacher);
        jdbc.update("UPDATE teacher SET academic_area = ? WHERE id_user = ?", requireText(academy, "La academia es obligatoria."), user.id());
        return teacherProfileFor(requireUser(user.id()));
    }

    @Transactional
    public Enrollment updateStudentGroup(long studentId, long groupId, long actorId, Role actorRole) {
        User actor = requireUser(actorId);
        assertActorRole(actor, actorRole);
        if (actor.role() != Role.admin) {
            throw ApiException.forbidden("Solo un administrador puede cambiar el grupo de un alumno.");
        }
        User student = requireStudent(studentId);
        CourseGroup group = requireGroup(groupId);
        Subject subject = requireSubject(group.subjectId());
        long enrollment = studentEnrollment(student.id());
        jdbc.update("UPDATE student SET group_name = ?, career = ?, semester = ? WHERE id_user = ?", group.group(), subject.career(), termLabel(subject.term()), studentId);
        ensureStudentSubject(enrollment, subject.id());
        return new Enrollment(studentId, groupId, subject.career());
    }

    public List<Enrollment> enrollmentsForStudent(long studentId) {
        requireStudent(studentId);
        return enrollments().stream().filter(enrollment -> enrollment.studentId() == studentId).toList();
    }

    public List<GroupCalendar> visibleGroupCalendars(Role role, Long userId) {
        if (role == Role.admin) {
            return groupCalendars();
        }
        User user = requireUser(requireUserId(userId));
        assertActorRole(user, role);
        return groupCalendars().stream().filter(calendar -> groupCalendarVisibleTo(calendar, user)).toList();
    }

    public GroupCalendar groupCalendar(long groupId, long actorId, Role actorRole) {
        User actor = requireUser(actorId);
        assertActorRole(actor, actorRole);
        GroupCalendar calendar = jdbc.query("SELECT * FROM group_calendar WHERE group_id = ?", (rs, rowNum) -> mapCalendar(rs), groupId)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("No hay un horario publicado para ese grupo."));
        if (!groupCalendarVisibleTo(calendar, actor)) {
            throw ApiException.forbidden("No tienes permiso para ver el horario de ese grupo.");
        }
        return calendar;
    }

    @Transactional
    public GroupCalendar uploadGroupCalendar(long groupId, byte[] pdfBytes, String filename, long actorId, Role actorRole) {
        User actor = requireUser(actorId);
        assertActorRole(actor, actorRole);
        if (actor.role() != Role.admin) {
            throw ApiException.forbidden("Solo un administrador puede subir horarios oficiales.");
        }
        CourseGroup group = requireGroup(groupId);
        validatePdfUpload(pdfBytes, filename);
        OfficialCalendarPdfParser.ParsedCalendar parsed = calendarPdfParser.parse(pdfBytes, group.group());
        jdbc.update("DELETE FROM group_calendar WHERE group_id = ?", groupId);
        long id = insert("""
                INSERT INTO group_calendar(group_id, source_filename, source_checksum, period, program, official_group, tutor,
                source_page, source_page_count, uploaded_at, uploaded_by, slots_json, warnings_json)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, groupId, cleanFilename(filename), checksum(pdfBytes), parsed.period(), parsed.program(), parsed.officialGroup(), parsed.tutor(),
                parsed.sourcePage(), parsed.sourcePageCount(), LocalDateTime.now(), actorId, json(parsed.slots()), json(parsed.warnings()));
        return jdbc.query("SELECT * FROM group_calendar WHERE id = ?", (rs, rowNum) -> mapCalendar(rs), id).getFirst();
    }

    @Transactional
    public UserNote createNote(long userId, String title, LocalDate date, LocalTime time, String info) {
        requireUser(userId);
        long id = insert("INSERT INTO user_note(id_user, title, note_date, note_time, info) VALUES (?, ?, ?, ?, ?)", userId,
                requireText(title, "El título de la nota es obligatorio."), requireDate(date), time == null ? LocalTime.of(9, 0) : time,
                info == null ? "" : info.trim());
        return jdbc.query("SELECT * FROM user_note WHERE id = ?", (rs, rowNum) -> mapNote(rs), id).getFirst();
    }

    @Transactional
    public UserNote updateNote(long id, long userId, String title, LocalDate date, LocalTime time, String info) {
        UserNote current = requireNote(id);
        if (current.userId() != userId) {
            throw ApiException.forbidden("Solo puedes editar tus propias notas.");
        }
        jdbc.update("UPDATE user_note SET title = ?, note_date = ?, note_time = ?, info = ? WHERE id = ?",
                requireText(title, "El título de la nota es obligatorio."), requireDate(date), time == null ? current.time() : time,
                info == null ? current.info() : info.trim(), id);
        return requireNote(id);
    }

    @Transactional
    public void deleteNote(long id, long userId) {
        UserNote current = requireNote(id);
        if (current.userId() != userId) {
            throw ApiException.forbidden("Solo puedes eliminar tus propias notas.");
        }
        jdbc.update("DELETE FROM user_note WHERE id = ?", id);
    }

    public List<UserNote> notesForUser(long userId) {
        requireUser(userId);
        return jdbc.query("SELECT * FROM user_note WHERE id_user = ? ORDER BY note_date, id", (rs, rowNum) -> mapNote(rs), userId);
    }

    @Transactional
    public Faculty createFaculty(String name) {
        long id = insert("INSERT INTO faculty(name) VALUES (?)", requireText(name, "El nombre de la facultad es obligatorio."));
        return new Faculty(id, requireText(name, "El nombre de la facultad es obligatorio."));
    }

    @Transactional
    public Faculty updateFaculty(long id, String name) {
        requireFaculty(id);
        String value = requireText(name, "El nombre de la facultad es obligatorio.");
        jdbc.update("UPDATE faculty SET name = ? WHERE id = ?", value, id);
        return new Faculty(id, value);
    }

    @Transactional
    public void deleteFaculty(long id) {
        requireFaculty(id);
        jdbc.update("DELETE FROM faculty WHERE id = ?", id);
    }

    @Transactional
    public NotificationItem openNotification(long id, long userId) {
        NotificationItem notification = requireNotificationForUser(id, userId);
        jdbc.update("UPDATE notification SET is_read = 'Si' WHERE id_noti = ? AND id_user = ?", id, userId);
        return notification.withRead(true);
    }

    @Transactional
    public void markAllNotificationsRead(long userId) {
        requireUser(userId);
        jdbc.update("UPDATE notification SET is_read = 'Si' WHERE id_user = ?", userId);
    }

    private String userSelect(String suffix) {
        return """
                SELECT u.id_user, u.full_name, u.email, u.password, u.role, u.active, s.enrollment, s.career student_career,
                       s.semester student_semester, t.academic_area teacher_academy
                FROM app_user u
                LEFT JOIN student s ON s.id_user = u.id_user
                LEFT JOIN teacher t ON t.id_user = u.id_user
                """ + suffix + " ORDER BY u.id_user";
    }

    private User mapUser(java.sql.ResultSet rs) throws java.sql.SQLException {
        Role role = Role.parse(rs.getString("role"));
        String studentNumber = nullableLong(rs, "enrollment") == null ? null : String.valueOf(rs.getLong("enrollment"));
        return new User(rs.getLong("id_user"), rs.getString("full_name"), rs.getString("email"), rs.getString("password"), role,
                studentNumber, rs.getString("student_career"), parseNullableTerm(rs.getString("student_semester")),
                rs.getString("teacher_academy"), rs.getBoolean("active"));
    }

    private Subject mapSubject(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Subject(rs.getLong("id_subject"), rs.getString("subject_name"), rs.getString("subject_code"),
                rs.getString("career"), parseRequiredTerm(rs.getString("semester")), rs.getInt("credits"), rs.getString("description"));
    }

    private TeacherProfile teacherProfileFor(User user) {
        TeacherExtra extra = jdbc.query("SELECT academic_area, biography, contact FROM teacher WHERE id_user = ?",
                (rs, rowNum) -> new TeacherExtra(rs.getString("academic_area"), rs.getString("biography"), rs.getString("contact")), user.id())
                .stream().findFirst().orElse(new TeacherExtra("", "", ""));
        List<Subject> taught = jdbc.query("""
                SELECT s.id_subject, s.subject_name, COALESCE(s.subject_code, s.subject_name) subject_code, s.career, s.semester, s.credits, s.description
                FROM taught_subjects ts
                JOIN teacher t ON t.id_teacher = ts.id_teacher
                JOIN subject s ON s.id_subject = ts.id_subject
                WHERE t.id_user = ?
                """, (rs, rowNum) -> mapSubject(rs), user.id());
        return new TeacherProfile(user.id(), user.name(), user.email(), extra.academy(),
                taught.stream().map(Subject::career).distinct().toList(), taught.stream().map(Subject::name).distinct().toList(),
                extra.bio(), extra.phone(), user.active());
    }

    private GroupCalendar mapCalendar(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new GroupCalendar(rs.getLong("id"), rs.getLong("group_id"), rs.getString("source_filename"), rs.getString("source_checksum"),
                rs.getString("period"), rs.getString("program"), rs.getString("official_group"), rs.getString("tutor"),
                rs.getInt("source_page"), rs.getInt("source_page_count"), rs.getObject("uploaded_at", LocalDateTime.class),
                rs.getLong("uploaded_by"), slots(rs.getString("slots_json")), strings(rs.getString("warnings_json")));
    }

    private UserNote mapNote(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new UserNote(rs.getLong("id"), rs.getLong("id_user"), rs.getString("title"), rs.getObject("note_date", LocalDate.class),
                rs.getObject("note_time", LocalTime.class), rs.getString("info"));
    }

    private void migrateUserRole(User current, Role targetRole, String name, String email) {
        if (current.role() == targetRole) return;

        if (current.role() == Role.teacher) {
            Long assignments = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM taught_subjects ts JOIN teacher t ON t.id_teacher = ts.id_teacher WHERE t.id_user = ?",
                    Long.class, current.id());
            if (assignments != null && assignments > 0) {
                throw ApiException.badRequest("No se puede cambiar el rol de un profesor con materias asignadas.");
            }
            jdbc.update("DELETE FROM teacher WHERE id_user = ?", current.id());
        } else if (current.role() == Role.student) {
            jdbc.update("DELETE FROM student WHERE id_user = ?", current.id());
        }

        if (targetRole == Role.student) {
            jdbc.update("INSERT INTO student(enrollment, full_name, email, group_name, career, semester, id_user) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    nextEnrollment(), name, email, "", "", null, current.id());
        } else if (targetRole == Role.teacher) {
            jdbc.update("INSERT INTO teacher(full_name, email, academic_area, biography, contact, profile_picture, id_user) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    name, email, "Sin academia", "", "", "", current.id());
        }
    }

    private User requireUser(long id) {
        return jdbc.query(userSelect("WHERE u.id_user = ?"), (rs, rowNum) -> mapUser(rs), id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("El usuario no existe."));
    }

    private java.util.Optional<User> findUserByEmail(String email) {
        return jdbc.query(userSelect("WHERE LOWER(u.email) = LOWER(?)"), (rs, rowNum) -> mapUser(rs), email).stream().findFirst();
    }

    private User requireStudent(long id) {
        User user = requireUser(id);
        if (user.role() != Role.student) {
            throw ApiException.badRequest("El usuario no es alumno.");
        }
        if (!user.active()) {
            throw ApiException.forbidden("La cuenta del alumno está inactiva.");
        }
        return user;
    }

    private long requireStudentId(Long id) {
        if (id == null) throw ApiException.badRequest("El id del alumno es obligatorio para este filtro.");
        requireStudent(id);
        return id;
    }

    private long requireUserId(Long id) {
        if (id == null) throw ApiException.badRequest("El id del usuario es obligatorio.");
        return id;
    }

    private Subject requireSubject(long id) {
        return jdbc.query("SELECT id_subject, subject_name, COALESCE(subject_code, subject_name) subject_code, career, semester, credits, description FROM subject WHERE id_subject = ?",
                (rs, rowNum) -> mapSubject(rs), id).stream().findFirst().orElseThrow(() -> ApiException.notFound("La materia no existe."));
    }

    private CourseGroup requireGroup(long id) {
        return groups().stream().filter(group -> group.id() == id).findFirst()
                .orElseThrow(() -> ApiException.notFound("El grupo no existe."));
    }

    private UserNote requireNote(long id) {
        return jdbc.query("SELECT * FROM user_note WHERE id = ?", (rs, rowNum) -> mapNote(rs), id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("La nota no existe."));
    }

    private Faculty requireFaculty(long id) {
        return jdbc.query("SELECT id, name FROM faculty WHERE id = ?", (rs, rowNum) -> new Faculty(rs.getLong("id"), rs.getString("name")), id)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("La facultad no existe."));
    }

    private NotificationItem requireNotification(long id) {
        return notifications().stream().filter(notification -> notification.id() == id).findFirst()
                .orElseThrow(() -> ApiException.notFound("La notificación no existe."));
    }

    private NotificationItem requireNotificationForUser(long id, long userId) {
        return notificationsForUser(userId).stream().filter(notification -> notification.id() == id).findFirst()
                .orElseThrow(() -> ApiException.notFound("La notificación no existe."));
    }

    private void ensureEmailAvailable(String email, Long currentUserId) {
        long count = currentUserId == null
                ? jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE LOWER(email) = LOWER(?)", Long.class, email)
                : jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE LOWER(email) = LOWER(?) AND id_user <> ?", Long.class, email, currentUserId);
        boolean exists = count > 0;
        if (exists) throw ApiException.conflict("Ya existe una cuenta con ese correo.");
    }

    private long insertUser(String name, String email, String password, Role role) {
        return insert("INSERT INTO app_user(full_name, role, email, password, creation_date, active) VALUES (?, ?, ?, ?, ?, ?)",
                name, role.name(), email, password, LocalDate.now(), true);
    }

    private long insert(String sql, Object... values) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            return statement;
        }, keys);
        if (keys.getKey() == null) throw new IllegalStateException("La base de datos no devolvió el identificador creado.");
        return keys.getKey().longValue();
    }

    private long nextEnrollment() {
        Long result = jdbc.queryForObject("SELECT COALESCE(MAX(enrollment), 20230000) + 1 FROM student", Long.class);
        return result == null ? 20230001L : result;
    }

    private long studentEnrollment(long userId) {
        Long enrollment = jdbc.queryForObject("SELECT enrollment FROM student WHERE id_user = ?", Long.class, userId);
        if (enrollment == null) throw ApiException.badRequest("El usuario no es alumno.");
        return enrollment;
    }

    private void ensureStudentSubject(long enrollment, long subjectId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM student_subject WHERE enrollment = ? AND id_subject = ?", Integer.class, enrollment, subjectId);
        if (count != null && count == 0) jdbc.update("INSERT INTO student_subject(enrollment, id_subject) VALUES (?, ?)", enrollment, subjectId);
    }

    private Set<Long> enrolledSubjectIds(long studentId) {
        return new LinkedHashSet<>(jdbc.query("""
                SELECT ss.id_subject FROM student_subject ss
                JOIN student s ON s.enrollment = ss.enrollment
                WHERE s.id_user = ?
                """, (rs, rowNum) -> rs.getLong("id_subject"), studentId));
    }

    private Set<Long> enrolledTeacherIds(long studentId) {
        return new LinkedHashSet<>(jdbc.query("""
                SELECT DISTINCT t.id_user FROM student_subject ss
                JOIN student s ON s.enrollment = ss.enrollment
                JOIN taught_subjects ts ON ts.id_subject = ss.id_subject AND ts.group_name = s.group_name
                JOIN teacher t ON t.id_teacher = ts.id_teacher
                WHERE s.id_user = ?
                """, (rs, rowNum) -> rs.getLong("id_user"), studentId));
    }

    private boolean groupCalendarVisibleTo(GroupCalendar calendar, User user) {
        if (user.role() == Role.admin) return true;
        CourseGroup calendarGroup = requireGroup(calendar.groupId());
        if (user.role() == Role.teacher) {
            return groups().stream().anyMatch(group -> Objects.equals(group.teacherId(), user.id()) && sameAcademicGroup(group, calendarGroup));
        }
        return jdbc.query("SELECT group_name FROM student WHERE id_user = ?", (rs, rowNum) -> rs.getString("group_name"), user.id()).stream()
                .anyMatch(label -> sameGroupLabel(label, calendarGroup.group()));
    }

    private boolean sameAcademicGroup(CourseGroup left, CourseGroup right) {
        return sameGroupLabel(left.group(), right.group());
    }

    private boolean sameGroupLabel(String left, String right) {
        return stripAccents(left).replaceAll("[^a-z0-9-]", "").equals(stripAccents(right).replaceAll("[^a-z0-9-]", ""));
    }

    private void assertActorRole(User actor, Role role) {
        if (actor.role() != role) throw new ApiException(HttpStatus.FORBIDDEN, "El rol enviado no coincide con el usuario.");
    }

    private long requireGroupId(Long groupId) {
        if (groupId == null) throw ApiException.badRequest("Selecciona un grupo.");
        return groupId;
    }

    private int validateTerm(Integer term) {
        if (term == null || term < 1 || term > 9) throw ApiException.badRequest("El cuatrimestre debe estar entre 1 y 9.");
        return term;
    }

    private int validatePositive(Integer value, String message) {
        if (value == null || value < 1) throw ApiException.badRequest(message);
        return value;
    }

    private LocalDate requireDate(LocalDate date) {
        if (date == null) throw ApiException.badRequest("Selecciona una fecha.");
        return date;
    }

    private Integer parseNullableTerm(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String digits = raw.replaceAll("\\D+", "");
        try { return Integer.parseInt(digits); } catch (NumberFormatException ignored) { return null; }
    }

    private int parseRequiredTerm(String raw) {
        Integer term = parseNullableTerm(raw);
        return term == null ? 0 : term;
    }

    private String termLabel(int term) {
        return term + "to";
    }

    private boolean passwordMatches(String raw, String stored) {
        return stored != null && (stored.startsWith("$2") ? passwords.matches(raw, stored) : Objects.equals(raw, stored));
    }

    private boolean isRead(String value) {
        return value != null && (value.equalsIgnoreCase("si") || value.equalsIgnoreCase("sí") || value.equalsIgnoreCase("true") || value.equals("1"));
    }

    private Long nullableLong(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private String json(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (Exception exception) { throw new IllegalStateException("No se pudo serializar el horario.", exception); }
    }

    private List<ScheduleSlot> slots(String value) {
        try { return objectMapper.readValue(value, new TypeReference<List<ScheduleSlot>>() {}); }
        catch (Exception exception) { throw new IllegalStateException("El horario guardado no es válido.", exception); }
    }

    private List<String> strings(String value) {
        try { return objectMapper.readValue(value, new TypeReference<List<String>>() {}); }
        catch (Exception exception) { throw new IllegalStateException("Las advertencias guardadas no son válidas.", exception); }
    }

    private void validatePdfUpload(byte[] bytes, String filename) {
        if (bytes == null || bytes.length == 0) throw ApiException.badRequest("Selecciona un archivo PDF.");
        if (bytes.length > 10 * 1024 * 1024) throw ApiException.badRequest("El PDF no puede superar 10 MB.");
        if (!cleanFilename(filename).toLowerCase().endsWith(".pdf")) throw ApiException.badRequest("El archivo debe tener extensión PDF.");
        if (bytes.length < 4 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
            throw ApiException.badRequest("El archivo no parece ser un PDF válido.");
        }
    }

    private String cleanFilename(String filename) {
        String value = filename == null ? "horario.pdf" : filename.trim();
        return value.isBlank() ? "horario.pdf" : value.replaceAll("[\\\\/]+", "_");
    }

    private String checksum(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException exception) { throw new IllegalStateException("SHA-256 no está disponible.", exception); }
    }

    private record PendingRegistration(String name, String email, String passwordHash, long groupId) {}
    private record TeacherExtra(String academy, String bio, String phone) {}
}
