package com.daino.app.service;

import static com.daino.app.common.ValidationUtils.normalizeName;
import static com.daino.app.common.ValidationUtils.requireText;
import static com.daino.app.common.ValidationUtils.stripAccents;
import static com.daino.app.common.ValidationUtils.validateFullName;
import static com.daino.app.common.ValidationUtils.validateInstitutionalEmail;
import static com.daino.app.common.ValidationUtils.validateStrongPassword;
import static com.daino.app.common.ValidationUtils.validateVerificationCode;

import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.common.ApiException;
import com.daino.app.domain.AcademicPeriod;
import com.daino.app.domain.CourseOffering;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.Faculty;
import com.daino.app.domain.NotificationItem;
import com.daino.app.domain.OfficialSchedule;
import com.daino.app.domain.Role;
import com.daino.app.domain.ScheduleSlot;
import com.daino.app.domain.ScheduleWarning;
import com.daino.app.domain.StudentGroup;
import com.daino.app.domain.Subject;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.domain.User;
import com.daino.app.domain.UserNote;
import com.daino.app.store.OfficialCalendarPdfParser;

/** Persistence and business rules for the coherent academic model. */
@Service
public class DainoDatabaseService {
    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final OfficialCalendarPdfParser calendarPdfParser = new OfficialCalendarPdfParser();

    public DainoDatabaseService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Faculty> faculties() {
        return jdbc.query("SELECT id, name, acronym, active FROM faculty ORDER BY acronym", (rs, row) ->
                new Faculty(rs.getLong("id"), rs.getString("name"), rs.getString("acronym"), rs.getBoolean("active")));
    }

    public List<StudentGroup> studentGroups() { return studentGroups(null); }

    public List<StudentGroup> studentGroups(Long facultyId) {
        String sql = "SELECT id, faculty_id, label, section_number, term_number, active FROM student_group"
                + (facultyId == null ? "" : " WHERE faculty_id = ?") + " ORDER BY faculty_id, term_number, section_number";
        return facultyId == null ? jdbc.query(sql, (rs, row) -> mapStudentGroup(rs))
                : jdbc.query(sql, (rs, row) -> mapStudentGroup(rs), facultyId);
    }

    public List<AcademicPeriod> academicPeriods() {
        return jdbc.query("SELECT id, year_value, code, name, start_date, end_date, active FROM academic_period ORDER BY start_date DESC",
                (rs, row) -> new AcademicPeriod(rs.getLong("id"), rs.getInt("year_value"), rs.getString("code"),
                        rs.getString("name"), rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class), rs.getBoolean("active")));
    }

    @Transactional
    public List<AcademicPeriod> generateAcademicPeriods(int year) {
        if (year < 2020 || year > 2100) throw ApiException.badRequest("El año no es válido.");
        insertPeriodIfMissing(year, "JAN_APR", "January - April " + year, LocalDate.of(year, 1, 7), LocalDate.of(year, 4, 30));
        insertPeriodIfMissing(year, "MAY_AUG", "May - August " + year, LocalDate.of(year, 5, 4), LocalDate.of(year, 8, 28));
        insertPeriodIfMissing(year, "SEP_DEC", "September - December " + year, LocalDate.of(year, 9, 2), LocalDate.of(year, 12, 19));
        return academicPeriods().stream().filter(period -> period.year() == year).toList();
    }

    public AcademicPeriod currentAcademicPeriod() {
        LocalDate today = LocalDate.now();
        List<AcademicPeriod> periods = academicPeriods();
        return periods.stream().filter(period -> !today.isBefore(period.startDate()) && !today.isAfter(period.endDate())).findFirst()
                .orElseGet(() -> periods.stream().filter(period -> !period.startDate().isBefore(today)).min(java.util.Comparator.comparing(AcademicPeriod::startDate))
                        .orElseGet(() -> periods.stream().max(java.util.Comparator.comparing(AcademicPeriod::endDate))
                                .orElseThrow(() -> ApiException.badRequest("No hay periodos académicos configurados."))));
    }

    public List<User> users() { return jdbc.query(userSelect(""), (rs, row) -> mapUser(rs)); }
    public List<User> usersExcept(long userId) { return jdbc.query(userSelect(" WHERE u.id <> ?"), (rs, row) -> mapUser(rs), userId); }
    public User authenticatedUser(long id) { return requireUser(id); }

    public boolean registrationEnabled() {
        return jdbc.query("SELECT setting_value FROM app_setting WHERE setting_key = 'student_self_registration_enabled'",
                (rs, row) -> Boolean.parseBoolean(rs.getString(1))).stream().findFirst().orElse(true);
    }

    @Transactional
    public void updateRegistrationEnabled(boolean enabled) {
        if (jdbc.update("UPDATE app_setting SET setting_value=?, updated_at=CURRENT_TIMESTAMP WHERE setting_key='student_self_registration_enabled'", Boolean.toString(enabled)) == 0) {
            jdbc.update("INSERT INTO app_setting (setting_key, setting_value) VALUES ('student_self_registration_enabled', ?)", Boolean.toString(enabled));
        }
    }

    public List<Subject> subjects() {
        return jdbc.query("SELECT id, name, code, credits, COALESCE(description, '') description, active FROM subject ORDER BY name",
                (rs, row) -> mapSubject(rs));
    }

    public List<Subject> filterSubjects(String ignoredFaculty, boolean mineOnly, Long ignoredStudentId) { return subjects(); }

    public List<CourseOffering> courseOfferings(Role role, long userId, Long facultyId, Long groupId, Long periodId, Long subjectId, Long teacherId) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        java.util.ArrayList<Object> values = new java.util.ArrayList<>();
        if (role == Role.teacher) { where.append(" AND co.teacher_user_id = ?"); values.add(userId); }
        if (role == Role.student) { where.append(" AND co.student_group_id = (SELECT active_group_id FROM student_profile WHERE user_id = ?) AND co.academic_period_id = ?"); values.add(userId); values.add(currentAcademicPeriod().id()); }
        appendFilter(where, values, "co.faculty_id", facultyId);
        appendFilter(where, values, "co.student_group_id", groupId);
        appendFilter(where, values, "co.academic_period_id", periodId);
        appendFilter(where, values, "co.subject_id", subjectId);
        appendFilter(where, values, "co.teacher_user_id", teacherId);
        return jdbc.query(offeringSelect(where.toString()), (rs, row) -> mapOffering(rs), values.toArray());
    }

    public List<TeacherProfile> teachers() {
        return jdbc.query(userSelect(" WHERE u.role = 'teacher'"), (rs, row) -> mapUser(rs)).stream().map(this::teacherProfileFor).toList();
    }

    public List<TeacherProfile> filterTeachers(String subject, String faculty, boolean mineOnly, Long studentId) {
        if (!mineOnly || studentId == null) return teachers();
        Set<Long> ids = new LinkedHashSet<>();
        for (CourseOffering offering : courseOfferings(Role.student, studentId, null, null, null, null, null)) ids.add(offering.teacherId());
        return teachers().stream().filter(teacher -> ids.contains(teacher.id())).toList();
    }

    public List<Enrollment> enrollments() {
        return jdbc.query(enrollmentSelect(""), (rs, row) -> mapEnrollment(rs));
    }

    public List<Enrollment> enrollmentsForStudent(long studentId) {
        return jdbc.query(enrollmentSelect(" WHERE sp.user_id = ?"), (rs, row) -> mapEnrollment(rs), studentId);
    }

    public User login(String rawEmail, String password) {
        String email = validateInstitutionalEmail(rawEmail);
        User user = findUserByEmail(email).orElseThrow(() -> ApiException.badRequest("Correo o contraseña incorrectos."));
        if (!user.active() || !passwords.matches(requireText(password, "Escribe tu contraseña."), user.password()))
            throw ApiException.badRequest("Correo o contraseña incorrectos.");
        return user;
    }

    @Transactional
    public User startRegistration(String rawName, String rawEmail, String password, String confirmPassword, long facultyId, long groupId) {
        if (!registrationEnabled()) throw ApiException.forbidden("El autoregistro de alumnos esta desactivado temporalmente.");
        validateFullName(rawName); validateStrongPassword(password);
        if (!password.equals(confirmPassword)) throw ApiException.badRequest("Las contraseñas no coinciden.");
        String email = validateStudentEmail(rawEmail);
        if (findUserByEmail(email).isPresent() || jdbc.queryForObject("SELECT COUNT(*) FROM pending_registration WHERE email = ?", Long.class, email) > 0)
            throw ApiException.conflict("Ya existe una cuenta o registro pendiente con ese correo.");
        String studentNumber = email.substring(0, email.indexOf('@'));
        StudentGroup group = requireStudentGroup(groupId);
        if (group.facultyId() != facultyId) throw ApiException.badRequest("El grupo no pertenece a la faculty seleccionada.");
        Faculty faculty = requireFaculty(facultyId);
        jdbc.update("INSERT INTO pending_registration (full_name, email, password_hash, student_number, faculty_id, student_group_id, verification_code, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                normalizeName(rawName), email, passwords.encode(password), studentNumber, facultyId, groupId, "12345", LocalDateTime.now().plusHours(24));
        return new User(0, normalizeName(rawName), email, "", Role.student, studentNumber, faculty.name(), group.term(), null, true);
    }

    @Transactional
    public User verifyRegistration(String rawEmail, String code) {
        String email = validateStudentEmail(rawEmail); validateVerificationCode(code);
        PendingRegistration pending = jdbc.query("SELECT * FROM pending_registration WHERE email = ?", (rs, row) -> new PendingRegistration(
                rs.getString("full_name"), rs.getString("email"), rs.getString("password_hash"), rs.getString("student_number"),
                rs.getLong("faculty_id"), rs.getLong("student_group_id"), rs.getString("verification_code"), rs.getObject("expires_at", LocalDateTime.class)), email)
                .stream().findFirst().orElseThrow(() -> ApiException.badRequest("No existe un registro pendiente para ese correo."));
        if (pending.expiresAt().isBefore(LocalDateTime.now())) throw ApiException.badRequest("El registro pendiente ya expiro.");
        long userId = insertUser(pending.name(), pending.email(), pending.passwordHash(), Role.student);
        jdbc.update("INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id) VALUES (?, ?, ?, ?)", userId, pending.studentNumber(), pending.facultyId(), pending.groupId());
        jdbc.update("DELETE FROM pending_registration WHERE email = ?", email);
        return requireUser(userId);
    }

    @Transactional
    public User resetPassword(String rawEmail, String code, String newPassword, String confirmPassword) {
        validateInstitutionalEmail(rawEmail); validateVerificationCode(code); validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) throw ApiException.badRequest("Las contraseñas no coinciden.");
        User user = findUserByEmail(rawEmail).orElseThrow(() -> ApiException.badRequest("No existe esa cuenta."));
        if (!"12345".equals(code)) throw ApiException.badRequest("El código ya no es válido.");
        jdbc.update("UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", passwords.encode(newPassword), user.id());
        return requireUser(user.id());
    }

    @Transactional
    public User createUser(String rawName, String rawEmail, Role role, Long facultyId, Long groupId, String academy) {
        return createUser(rawName, rawEmail, role, facultyId, groupId, academy, "Temporary123");
    }

    @Transactional
    public User createUser(String rawName, String rawEmail, Role role, Long facultyId, Long groupId, String academy, String password) {
        validateFullName(rawName);
        validateStrongPassword(password);
        String email = role == Role.student ? validateStudentEmail(rawEmail) : validateInstitutionalEmail(rawEmail);
        if (findUserByEmail(email).isPresent()) throw ApiException.conflict("Ya existe un usuario con ese correo.");
        long id = insertUser(normalizeName(rawName), email, passwords.encode(password), role);
        createRoleProfile(id, role, email, facultyId, groupId, academy);
        return requireUser(id);
    }

    @Transactional
    public User updateUser(long id, String rawName, String rawEmail, Role requestedRole, Boolean active, Long facultyId, Long groupId, String academy) {
        return updateUser(id, rawName, rawEmail, requestedRole, active, facultyId, groupId, academy, null);
    }

    @Transactional
    public User updateUser(long id, String rawName, String rawEmail, Role requestedRole, Boolean active, Long facultyId, Long groupId, String academy, String password) {
        User user = requireUser(id);
        Role role = requestedRole == null ? user.role() : requestedRole;
        if (role != user.role()) throw ApiException.badRequest("Cambiar el rol requiere crear un usuario nuevo para preservar sus relaciones.");
        validateFullName(rawName);
        String email = role == Role.student ? validateStudentEmail(rawEmail) : validateInstitutionalEmail(rawEmail);
        Optional<User> existing = findUserByEmail(email);
        if (existing.isPresent() && existing.get().id() != id) throw ApiException.conflict("Ya existe un usuario con ese correo.");
        jdbc.update("UPDATE app_user SET full_name = ?, email = ?, active = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", normalizeName(rawName), email, active == null ? user.active() : active, id);
        if (password != null && !password.isBlank()) {
            validateStrongPassword(password);
            jdbc.update("UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", passwords.encode(password), id);
        }
        if (role == Role.student && groupId != null) assignStudentGroup(id, facultyId, groupId);
        if (role == Role.teacher && academy != null) jdbc.update("UPDATE teacher_profile SET academic_area = ? WHERE user_id = ?", requireText(academy, "El area academica es obligatoria."), id);
        return requireUser(id);
    }

    @Transactional
    public void deleteUser(long id) { jdbc.update("DELETE FROM app_user WHERE id = ?", requireUser(id).id()); }

    @Transactional
    public User updateProfile(long userId, String rawName) {
        User current = requireUser(userId);
        validateFullName(rawName);
        jdbc.update("UPDATE app_user SET full_name=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", normalizeName(rawName), userId);
        return requireUser(current.id());
    }

    public TeacherProfile teacher(long id) {
        User teacher = requireUserRole(id, Role.teacher);
        return teacherProfileFor(teacher);
    }

    @Transactional
    public TeacherProfile updateTeacher(long id, String rawName, String academy, String biography, String contact,
            List<Long> offeringIds) {
        User teacher = requireUserRole(id, Role.teacher);
        validateFullName(rawName);
        jdbc.update("UPDATE app_user SET full_name=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", normalizeName(rawName), id);
        jdbc.update("UPDATE teacher_profile SET academic_area=?, biography=?, contact=? WHERE user_id=?",
                requireText(academy, "El area academica es obligatoria."), nullableText(biography), nullableText(contact), id);
        if (offeringIds != null) {
            for (Long offeringId : offeringIds) {
                requireOffering(offeringId);
                jdbc.update("UPDATE course_offering SET teacher_user_id=? WHERE id=?", id, offeringId);
            }
        }
        return teacher(id);
    }

    @Transactional
    public User changePassword(long userId, String currentPassword, String newPassword, String confirmPassword) {
        User user = requireUser(userId);
        if (!passwords.matches(currentPassword, user.password())) throw ApiException.badRequest("La contraseña actual no es correcta.");
        validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) throw ApiException.badRequest("Las contraseñas no coinciden.");
        jdbc.update("UPDATE app_user SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", passwords.encode(newPassword), userId);
        return requireUser(userId);
    }

    @Transactional
    public Enrollment updateStudentGroup(long studentId, long facultyId, long groupId) {
        requireUserRole(studentId, Role.student); assignStudentGroup(studentId, facultyId, groupId);
        return enrollmentsForStudent(studentId).getFirst();
    }

    @Transactional
    public Subject createSubject(String name, String code, Integer credits, String description) {
        long id = insert("INSERT INTO subject (name, code, credits, description) VALUES (?, ?, ?, ?)", requireText(name, "El nombre es obligatorio."), nullableText(code), positiveOrZero(credits), nullableText(description));
        return requireSubject(id);
    }

    @Transactional
    public Subject updateSubject(long id, String name, String code, Integer credits, String description, Boolean active) {
        Subject current = requireSubject(id);
        jdbc.update("UPDATE subject SET name = ?, code = ?, credits = ?, description = ?, active = ? WHERE id = ?",
                name == null ? current.name() : requireText(name, "El nombre es obligatorio."), code == null ? current.code() : nullableText(code),
                credits == null ? current.credits() : positiveOrZero(credits), description == null ? current.description() : nullableText(description),
                active == null ? current.active() : active, id);
        return requireSubject(id);
    }

    @Transactional
    public void deleteSubject(long id) { jdbc.update("DELETE FROM subject WHERE id = ?", requireSubject(id).id()); }

    @Transactional
    public CourseOffering createCourseOffering(long facultyId, long groupId, long periodId, long subjectId, long teacherId) {
        validateOfferingReferences(facultyId, groupId, periodId, subjectId, teacherId);
        long id;
        try {
            id = insert("INSERT INTO course_offering (faculty_id, student_group_id, academic_period_id, subject_id, teacher_user_id) VALUES (?, ?, ?, ?, ?)", facultyId, groupId, periodId, subjectId, teacherId);
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("Ya existe esta materia para el grupo y periodo seleccionados.");
        }
        return requireOffering(id);
    }

    @Transactional
    public CourseOffering updateCourseOffering(long id, long facultyId, long groupId, long periodId, long subjectId, long teacherId, Boolean active) {
        CourseOffering current = requireOffering(id);
        validateOfferingReferences(facultyId, groupId, periodId, subjectId, teacherId);
        jdbc.update("UPDATE course_offering SET faculty_id=?, student_group_id=?, academic_period_id=?, subject_id=?, teacher_user_id=?, active=? WHERE id=?",
                facultyId, groupId, periodId, subjectId, teacherId, active == null ? current.active() : active, id);
        return requireOffering(id);
    }

    @Transactional
    public void deleteCourseOffering(long id) { jdbc.update("DELETE FROM course_offering WHERE id = ?", requireOffering(id).id()); }

    public List<OfficialSchedule> visibleSchedules(Role role, long userId) {
        String where = switch (role) {
            case admin -> "";
            case student -> " WHERE os.status = 'published' AND os.student_group_id = (SELECT active_group_id FROM student_profile WHERE user_id = ?)";
            case teacher -> " WHERE os.status = 'published' AND EXISTS (SELECT 1 FROM course_offering co WHERE co.student_group_id = os.student_group_id AND co.academic_period_id = os.academic_period_id AND co.teacher_user_id = ?)";
        };
        List<Long> ids = role == Role.admin ? jdbc.query("SELECT id FROM official_schedule ORDER BY uploaded_at DESC", (rs, row) -> rs.getLong(1))
                : jdbc.query("SELECT os.id FROM official_schedule os" + where + " ORDER BY os.uploaded_at DESC", (rs, row) -> rs.getLong(1), userId);
        return ids.stream().map(this::requireSchedule).toList();
    }

    public OfficialSchedule schedule(long id, Role role, long userId) {
        OfficialSchedule schedule = requireSchedule(id);
        if (role != Role.admin && visibleSchedules(role, userId).stream().noneMatch(item -> item.id() == id)) throw ApiException.forbidden("No tienes acceso a este horario.");
        return schedule;
    }

    @Transactional
    public ScheduleImportResult uploadSchedules(Long requestedPeriodId, byte[] pdfBytes, String filename, long actorId) {
        validatePdfUpload(pdfBytes, filename);
        List<OfficialCalendarPdfParser.ParsedCalendar> parsedCalendars = calendarPdfParser.parseAll(pdfBytes);
        long periodId = resolvePdfPeriodId(requestedPeriodId, parsedCalendars);
        java.util.ArrayList<OfficialSchedule> schedules = new java.util.ArrayList<>();
        java.util.ArrayList<String> warnings = new java.util.ArrayList<>();
        for (OfficialCalendarPdfParser.ParsedCalendar parsed : parsedCalendars) {
            DetectedGroup detected = detectGroup(parsed.officialGroup(), parsed.program());
            if (detected == null) {
                warnings.add("Pagina " + parsed.sourcePage() + ": no se pudo relacionar el grupo '" + parsed.officialGroup() + "'.");
                continue;
            }
            schedules.add(createParsedSchedule(detected.facultyId(), detected.groupId(), periodId, pdfBytes, filename, actorId, parsed));
        }
        if (schedules.isEmpty() && warnings.isEmpty()) warnings.add("No se detectaron horarios relacionables dentro del PDF.");
        return new ScheduleImportResult(schedules, warnings);
    }

    @Transactional
    public OfficialSchedule uploadSchedule(long facultyId, long groupId, long periodId, byte[] pdfBytes, String filename, long actorId) {
        StudentGroup group = requireStudentGroup(groupId);
        OfficialCalendarPdfParser.ParsedCalendar parsed = calendarPdfParser.parse(pdfBytes, group.group());
        return createParsedSchedule(facultyId, groupId, periodId, pdfBytes, filename, actorId, parsed);
    }

    private OfficialSchedule createParsedSchedule(long facultyId, long groupId, long periodId, byte[] pdfBytes, String filename,
            long actorId, OfficialCalendarPdfParser.ParsedCalendar parsed) {
        StudentGroup group = requireStudentGroup(groupId);
        if (group.facultyId() != facultyId) throw ApiException.badRequest("El grupo detectado no pertenece a la faculty detectada.");
        jdbc.update("DELETE FROM official_schedule WHERE student_group_id = ? AND academic_period_id = ?", groupId, periodId);
        long scheduleId = insert("INSERT INTO official_schedule (student_group_id, academic_period_id, status, source_filename, source_checksum, source_page, source_page_count, uploaded_by) VALUES (?, ?, 'draft', ?, ?, ?, ?, ?)",
                groupId, periodId, cleanFilename(filename), checksum(pdfBytes), parsed.sourcePage(), parsed.sourcePageCount(), actorId);
        ensureOfferingsFromPdf(parsed.slots(), facultyId, groupId, periodId);
        List<CourseOffering> offers = courseOfferings(Role.admin, actorId, facultyId, groupId, periodId, null, null);
        int unmatchedSlots = 0;
        for (ScheduleSlot slot : parsed.slots()) {
            Match match = closestOffering(slot, offers);
            insert("INSERT INTO schedule_slot (official_schedule_id, day_of_week, start_time, end_time, subject_text, subject_code_text, teacher_text, room, course_offering_id, match_confidence, needs_review) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    scheduleId, slot.day(), LocalTime.parse(slot.startTime()), LocalTime.parse(slot.endTime()), slot.subjectName(), nullableText(slot.subjectCode()), nullableText(slot.teacher()), nullableText(slot.room()), match.offeringId(), match.confidence(), match.offeringId() == null);
            if (match.offeringId() == null) unmatchedSlots++;
        }
        if (unmatchedSlots > 0) addWarning(scheduleId, "unmatched_slots", unmatchedSlots + " bloques quedaron sin oferta academica relacionada.", "Revisar bloques marcados en el horario.");
        for (String warning : parsed.warnings()) addWarning(scheduleId, "parser", warning, null);
        return requireSchedule(scheduleId);
    }

    private long resolvePdfPeriodId(Long requestedPeriodId, List<OfficialCalendarPdfParser.ParsedCalendar> parsedCalendars) {
        if (requestedPeriodId != null && requestedPeriodId > 0) return requirePeriod(requestedPeriodId).id();
        List<AcademicPeriod> periods = academicPeriods();
        for (OfficialCalendarPdfParser.ParsedCalendar parsed : parsedCalendars) {
            AcademicPeriod detected = matchAcademicPeriod(parsed.period(), periods);
            if (detected != null) return detected.id();
        }
        return currentAcademicPeriod().id();
    }

    private AcademicPeriod matchAcademicPeriod(String rawPeriod, List<AcademicPeriod> periods) {
        String normalized = normalize(rawPeriod == null ? "" : rawPeriod);
        if (normalized.isBlank()) return null;
        Integer year = null;
        Matcher yearMatcher = Pattern.compile("\\b(20\\d{2})\\b").matcher(rawPeriod == null ? "" : rawPeriod);
        if (yearMatcher.find()) year = Integer.parseInt(yearMatcher.group(1));
        String code = null;
        if (normalized.contains("enero") || normalized.contains("january") || normalized.contains("abril") || normalized.contains("april")) code = "JAN_APR";
        else if (normalized.contains("mayo") || normalized.contains("may") || normalized.contains("agosto") || normalized.contains("august")) code = "MAY_AUG";
        else if (normalized.contains("septiembre") || normalized.contains("september") || normalized.contains("diciembre") || normalized.contains("december")) code = "SEP_DEC";
        if (code == null) return null;
        final Integer detectedYear = year;
        final String detectedCode = code;
        return periods.stream()
                .filter(period -> detectedYear == null || period.year() == detectedYear)
                .filter(period -> period.code().equalsIgnoreCase(detectedCode))
                .findFirst()
                .orElseGet(() -> periods.stream().filter(period -> period.code().equalsIgnoreCase(detectedCode)).findFirst().orElse(null));
    }

    private DetectedGroup detectGroup(String rawOfficialGroup, String program) {
        String value = rawOfficialGroup == null ? "" : rawOfficialGroup.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9-]", "");
        Matcher matcher = Pattern.compile("^([A-Z]+)([1-9])-([1-5])$").matcher(value);
        if (!matcher.matches()) return null;
        String acronym = matcher.group(1);
        int term = Integer.parseInt(matcher.group(2));
        int section = Integer.parseInt(matcher.group(3));
        Faculty faculty = faculties().stream().filter(item -> item.acronym().equalsIgnoreCase(acronym)).findFirst().orElse(null);
        if (faculty == null && acronym.equals("TI")) {
            faculty = faculties().stream().filter(item -> item.acronym().equalsIgnoreCase("TIID")).findFirst().orElse(null);
        }
        if (faculty == null && program != null && !program.isBlank()) {
            String normalizedProgram = normalize(program);
            faculty = faculties().stream().filter(item -> {
                String normalizedName = normalize(item.name());
                return normalizedName.contains(normalizedProgram) || normalizedProgram.contains(normalizedName);
            }).findFirst().orElse(null);
        }
        if (faculty == null) return null;
        StudentGroup group = studentGroups(faculty.id()).stream()
                .filter(item -> item.section() == section && item.term() == term).findFirst().orElse(null);
        return group == null ? null : new DetectedGroup(faculty.id(), group.id());
    }

    private void ensureOfferingsFromPdf(List<ScheduleSlot> slots, long facultyId, long groupId, long periodId) {
        List<Subject> availableSubjects = subjects();
        List<User> availableTeachers = users().stream().filter(item -> item.role() == Role.teacher).toList();
        java.util.Set<Long> offeredSubjectIds = new java.util.HashSet<>(jdbc.query(
                "SELECT subject_id FROM course_offering WHERE faculty_id=? AND student_group_id=? AND academic_period_id=?",
                (rs, row) -> rs.getLong(1), facultyId, groupId, periodId));
        for (ScheduleSlot slot : slots) {
            Subject subject = availableSubjects.stream().filter(item -> !normalize(slot.subjectCode()).isBlank()
                    && normalize(slot.subjectCode()).equals(normalize(item.code()))).findFirst()
                    .orElseGet(() -> availableSubjects.stream().filter(item -> !normalize(slot.subjectName()).isBlank()
                            && (normalize(item.name()).contains(normalize(slot.subjectName())) || normalize(slot.subjectName()).contains(normalize(item.name())))).findFirst().orElse(null));
            User teacher = availableTeachers.stream().filter(item -> !normalize(slot.teacher()).isBlank()
                    && normalize(slot.teacher()).contains(normalize(item.name()))).findFirst().orElse(null);
            if (subject == null || teacher == null) continue;
            if ((subject.code() == null || subject.code().isBlank()) && slot.subjectCode() != null && !slot.subjectCode().isBlank())
                jdbc.update("UPDATE subject SET code=? WHERE id=?", slot.subjectCode().trim(), subject.id());
            if (offeredSubjectIds.add(subject.id())) {
                jdbc.update("INSERT INTO course_offering (faculty_id, student_group_id, academic_period_id, subject_id, teacher_user_id) VALUES (?, ?, ?, ?, ?)",
                        facultyId, groupId, periodId, subject.id(), teacher.id());
            }
        }
    }

    @Transactional
    public OfficialSchedule updateScheduleSlot(long scheduleId, long slotId, Long offeringId, String room) {
        requireSchedule(scheduleId);
        int updated = jdbc.update("UPDATE schedule_slot SET course_offering_id = ?, room = COALESCE(?, room), match_confidence = ?, needs_review = ? WHERE id = ? AND official_schedule_id = ?",
                offeringId, room == null || room.isBlank() ? null : room.trim(), offeringId == null ? null : 100.0, offeringId == null, slotId, scheduleId);
        if (updated == 0) throw ApiException.badRequest("El bloque del horario no existe.");
        if (offeringId != null) requireOffering(offeringId);
        return requireSchedule(scheduleId);
    }

    @Transactional
    public OfficialSchedule resolveScheduleWarning(long scheduleId, long warningId, long actorId) {
        int updated = jdbc.update("UPDATE schedule_parse_warning SET resolved=TRUE, resolved_by=?, resolved_at=CURRENT_TIMESTAMP WHERE id=? AND official_schedule_id=?", actorId, warningId, scheduleId);
        if (updated == 0) throw ApiException.badRequest("La advertencia no existe.");
        return requireSchedule(scheduleId);
    }

    @Transactional
    public OfficialSchedule publishSchedule(long scheduleId) {
        requireSchedule(scheduleId);
        int pending = jdbc.queryForObject("SELECT COUNT(*) FROM schedule_slot WHERE official_schedule_id = ? AND needs_review = TRUE", Integer.class, scheduleId)
                + jdbc.queryForObject("SELECT COUNT(*) FROM schedule_parse_warning WHERE official_schedule_id = ? AND resolved = FALSE", Integer.class, scheduleId);
        if (pending > 0) throw ApiException.badRequest("Resuelve todas las advertencias y bloques pendientes antes de publicar.");
        jdbc.update("UPDATE official_schedule SET status = 'archived' WHERE student_group_id = (SELECT student_group_id FROM official_schedule WHERE id = ?) AND academic_period_id = (SELECT academic_period_id FROM official_schedule WHERE id = ?) AND status = 'published'", scheduleId, scheduleId);
        jdbc.update("UPDATE official_schedule SET status = 'published', published_at = CURRENT_TIMESTAMP WHERE id = ?", scheduleId);
        return requireSchedule(scheduleId);
    }

    @Transactional
    public OfficialSchedule archiveSchedule(long scheduleId) { jdbc.update("UPDATE official_schedule SET status = 'archived' WHERE id = ?", scheduleId); return requireSchedule(scheduleId); }

    public List<UserNote> notesForUser(long userId) {
        return jdbc.query("SELECT id, user_id, title, note_date, note_time, info FROM user_note WHERE user_id=? ORDER BY note_date, note_time", (rs, row) -> mapNote(rs), userId);
    }
    @Transactional public UserNote createNote(long userId, String title, LocalDate date, LocalTime time, String info) {
        long id = insert("INSERT INTO user_note (user_id, title, note_date, note_time, info) VALUES (?, ?, ?, ?, ?)", userId, requireText(title, "El titulo es obligatorio."), date, time, info == null ? "" : info.trim()); return requireNote(id);
    }
    @Transactional public UserNote updateNote(long id, long userId, String title, LocalDate date, LocalTime time, String info) {
        if (jdbc.update("UPDATE user_note SET title=?, note_date=?, note_time=?, info=?, updated_at=CURRENT_TIMESTAMP WHERE id=? AND user_id=?", requireText(title, "El titulo es obligatorio."), date, time, info == null ? "" : info.trim(), id, userId) == 0) throw ApiException.forbidden("No puedes editar esta nota."); return requireNote(id);
    }
    @Transactional public void deleteNote(long id, long userId) { if (jdbc.update("DELETE FROM user_note WHERE id=? AND user_id=?", id, userId) == 0) throw ApiException.forbidden("No puedes eliminar esta nota."); }

    @Transactional
    public Faculty createFaculty(String name, String acronym) {
        String cleanName = requireText(name, "El nombre de la faculty es obligatorio.");
        String cleanAcronym = requireText(acronym, "Las siglas son obligatorias.").toUpperCase(Locale.ROOT);
        long id = insert("INSERT INTO faculty (name, acronym) VALUES (?, ?)", cleanName, cleanAcronym);
        for (int section = 1; section <= 5; section++) for (int term = 1; term <= 9; term++)
            jdbc.update("INSERT INTO student_group (faculty_id, section_number, term_number, label) VALUES (?, ?, ?, ?)", id, section, term, term + "-" + section);
        return requireFaculty(id);
    }

    @Transactional public Faculty updateFaculty(long id, String name, String acronym, Boolean active) {
        Faculty current = requireFaculty(id);
        jdbc.update("UPDATE faculty SET name=?, acronym=?, active=? WHERE id=?", name == null ? current.name() : requireText(name, "El nombre es obligatorio."), acronym == null ? current.acronym() : requireText(acronym, "Las siglas son obligatorias.").toUpperCase(Locale.ROOT), active == null ? current.active() : active, id);
        return requireFaculty(id);
    }
    @Transactional public void deleteFaculty(long id) { jdbc.update("DELETE FROM faculty WHERE id=?", requireFaculty(id).id()); }

    public List<NotificationItem> notificationsForUser(long userId) {
        return jdbc.query("SELECT n.id, n.type, creator.full_name sender, n.title, n.message, nr.read_at, n.created_at FROM notification_recipient nr JOIN notification n ON n.id=nr.notification_id JOIN app_user creator ON creator.id=n.created_by WHERE nr.user_id=? ORDER BY n.created_at DESC", (rs, row) -> new NotificationItem(rs.getLong("id"), rs.getString("type"), rs.getString("sender"), rs.getString("title"), rs.getString("message"), "", rs.getTimestamp("read_at") != null, rs.getObject("created_at", LocalDateTime.class).toLocalDate()), userId);
    }

    @Transactional
    public NotificationItem createNotification(long actorId, String title, String message, String type, List<NotificationTargetInput> targets) {
        long id = insert("INSERT INTO notification (created_by, title, message, type) VALUES (?, ?, ?, ?)", actorId, requireText(title, "El titulo es obligatorio."), requireText(message, "El mensaje es obligatorio."), requireText(type, "El tipo es obligatorio."));
        Set<Long> recipients = new LinkedHashSet<>();
        for (NotificationTargetInput target : targets == null || targets.isEmpty() ? List.of(new NotificationTargetInput("all", null)) : targets) {
            String targetType = requireText(target.type(), "El tipo de destinatario es obligatorio.").toLowerCase(Locale.ROOT);
            jdbc.update("INSERT INTO notification_target (notification_id, target_type, target_value) VALUES (?, ?, ?)", id, targetType, target.value());
            recipients.addAll(targetUsers(targetType, target.value()));
        }
        for (Long recipient : recipients) jdbc.update("INSERT INTO notification_recipient (notification_id, user_id) VALUES (?, ?)", id, recipient);
        return notificationsForUser(actorId).stream().filter(item -> item.id() == id).findFirst().orElse(new NotificationItem(id, type, requireUser(actorId).name(), title, message, "", false, LocalDate.now()));
    }

    @Transactional public NotificationItem openNotification(long id, long userId) { jdbc.update("UPDATE notification_recipient SET read_at=CURRENT_TIMESTAMP WHERE notification_id=? AND user_id=?", id, userId); return notificationsForUser(userId).stream().filter(item -> item.id() == id).findFirst().orElseThrow(() -> ApiException.badRequest("La notificacion no existe.")); }
    @Transactional public void markAllNotificationsRead(long userId) { jdbc.update("UPDATE notification_recipient SET read_at=CURRENT_TIMESTAMP WHERE user_id=? AND read_at IS NULL", userId); }

    private void insertPeriodIfMissing(int year, String code, String name, LocalDate start, LocalDate end) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM academic_period WHERE year_value=? AND code=?", Integer.class, year, code) == 0)
            jdbc.update("INSERT INTO academic_period (year_value, code, name, start_date, end_date) VALUES (?, ?, ?, ?, ?)", year, code, name, start, end);
    }
    private String userSelect(String suffix) { return "SELECT u.id, u.full_name, u.email, u.password_hash, u.role, u.active, sp.student_number, f.name career, sg.term_number, tp.academic_area FROM app_user u LEFT JOIN student_profile sp ON sp.user_id=u.id LEFT JOIN faculty f ON f.id=sp.faculty_id LEFT JOIN student_group sg ON sg.id=sp.active_group_id LEFT JOIN teacher_profile tp ON tp.user_id=u.id " + suffix; }
    private String offeringSelect(String suffix) { return "SELECT co.id, co.faculty_id, f.acronym faculty, co.student_group_id, sg.label group_label, co.academic_period_id, ap.name period, co.subject_id, s.name subject, COALESCE(s.code, '') subject_code, co.teacher_user_id, u.full_name teacher, co.active, (SELECT COUNT(*) FROM student_profile sp WHERE sp.active_group_id=co.student_group_id) students FROM course_offering co JOIN faculty f ON f.id=co.faculty_id JOIN student_group sg ON sg.id=co.student_group_id JOIN academic_period ap ON ap.id=co.academic_period_id JOIN subject s ON s.id=co.subject_id JOIN app_user u ON u.id=co.teacher_user_id " + suffix + " ORDER BY ap.start_date DESC, sg.label, s.name"; }
    private String enrollmentSelect(String suffix) { return "SELECT sp.user_id, sp.active_group_id, sp.faculty_id, f.name career, sg.label group_label, sg.term_number FROM student_profile sp JOIN faculty f ON f.id=sp.faculty_id JOIN student_group sg ON sg.id=sp.active_group_id" + suffix; }
    private User mapUser(java.sql.ResultSet rs) throws java.sql.SQLException { Integer term=(Integer)rs.getObject("term_number"); return new User(rs.getLong("id"), rs.getString("full_name"), rs.getString("email"), rs.getString("password_hash"), Role.parse(rs.getString("role")), rs.getString("student_number"), rs.getString("career"), term, rs.getString("academic_area"), rs.getBoolean("active")); }
    private StudentGroup mapStudentGroup(java.sql.ResultSet rs) throws java.sql.SQLException { return new StudentGroup(rs.getLong("id"), rs.getLong("faculty_id"), rs.getString("label"), rs.getInt("section_number"), rs.getInt("term_number"), rs.getBoolean("active")); }
    private Subject mapSubject(java.sql.ResultSet rs) throws java.sql.SQLException { return new Subject(rs.getLong("id"), rs.getString("name"), rs.getString("code"), rs.getInt("credits"), rs.getString("description"), rs.getBoolean("active")); }
    private CourseOffering mapOffering(java.sql.ResultSet rs) throws java.sql.SQLException { return new CourseOffering(rs.getLong("id"), rs.getLong("faculty_id"), rs.getString("faculty"), rs.getLong("student_group_id"), rs.getString("group_label"), rs.getLong("academic_period_id"), rs.getString("period"), rs.getLong("subject_id"), rs.getString("subject"), rs.getString("subject_code"), rs.getLong("teacher_user_id"), rs.getString("teacher"), rs.getBoolean("active"), rs.getInt("students")); }
    private Enrollment mapEnrollment(java.sql.ResultSet rs) throws java.sql.SQLException { return new Enrollment(rs.getLong("user_id"), rs.getLong("active_group_id"), rs.getLong("faculty_id"), rs.getString("career"), rs.getString("group_label"), rs.getInt("term_number")); }
    private TeacherProfile teacherProfileFor(User user) { List<CourseOffering> offers=courseOfferings(Role.admin, user.id(), null, null, null, null, user.id()); return new TeacherProfile(user.id(), user.name(), user.email(), user.academy(), offers.stream().map(CourseOffering::faculty).distinct().toList(), offers.stream().map(CourseOffering::subject).distinct().toList(), teacherBio(user.id()), teacherContact(user.id()), user.active()); }
    private String teacherBio(long userId) { return jdbc.queryForObject("SELECT COALESCE(biography, '') FROM teacher_profile WHERE user_id=?", String.class, userId); }
    private String teacherContact(long userId) { return jdbc.queryForObject("SELECT COALESCE(contact, '') FROM teacher_profile WHERE user_id=?", String.class, userId); }
    private UserNote mapNote(java.sql.ResultSet rs) throws java.sql.SQLException { return new UserNote(rs.getLong("id"), rs.getLong("user_id"), rs.getString("title"), rs.getObject("note_date", LocalDate.class), rs.getObject("note_time", LocalTime.class), rs.getString("info")); }
    private User requireUser(long id) { return jdbc.query(userSelect(" WHERE u.id=?"), (rs,row)->mapUser(rs), id).stream().findFirst().orElseThrow(() -> ApiException.badRequest("El usuario no existe.")); }
    private Optional<User> findUserByEmail(String email) { return jdbc.query(userSelect(" WHERE LOWER(u.email)=LOWER(?)"), (rs,row)->mapUser(rs), email).stream().findFirst(); }
    private Faculty requireFaculty(long id) { return faculties().stream().filter(item -> item.id()==id).findFirst().orElseThrow(() -> ApiException.badRequest("La faculty no existe.")); }
    private StudentGroup requireStudentGroup(long id) { return studentGroups().stream().filter(item -> item.id()==id).findFirst().orElseThrow(() -> ApiException.badRequest("El grupo no existe.")); }
    private AcademicPeriod requirePeriod(long id) { return academicPeriods().stream().filter(item -> item.id()==id).findFirst().orElseThrow(() -> ApiException.badRequest("El periodo academico no existe.")); }
    private Subject requireSubject(long id) { return subjects().stream().filter(item -> item.id()==id).findFirst().orElseThrow(() -> ApiException.badRequest("La materia no existe.")); }
    private User requireUserRole(long id, Role role) { User user=requireUser(id); if(user.role()!=role) throw ApiException.badRequest("El usuario no tiene el rol requerido."); return user; }
    private CourseOffering requireOffering(long id) { return jdbc.query(offeringSelect(" WHERE co.id=?"), (rs,row)->mapOffering(rs), id).stream().findFirst().orElseThrow(() -> ApiException.badRequest("La oferta academica no existe.")); }
    private UserNote requireNote(long id) { return jdbc.query("SELECT id, user_id, title, note_date, note_time, info FROM user_note WHERE id=?", (rs,row)->mapNote(rs), id).stream().findFirst().orElseThrow(() -> ApiException.badRequest("La nota no existe.")); }
    private OfficialSchedule requireSchedule(long id) { return jdbc.query("SELECT os.*, sg.label, ap.name period FROM official_schedule os JOIN student_group sg ON sg.id=os.student_group_id JOIN academic_period ap ON ap.id=os.academic_period_id WHERE os.id=?", (rs,row)->new OfficialSchedule(rs.getLong("id"), rs.getLong("student_group_id"), rs.getString("label"), rs.getLong("academic_period_id"), rs.getString("period"), rs.getString("status"), rs.getString("source_filename"), rs.getObject("source_page", Integer.class)==null?0:rs.getInt("source_page"), rs.getObject("source_page_count", Integer.class)==null?0:rs.getInt("source_page_count"), rs.getObject("uploaded_at", LocalDateTime.class), rs.getObject("uploaded_by", Long.class), rs.getObject("published_at", LocalDateTime.class), scheduleSlots(rs.getLong("id")), scheduleWarnings(rs.getLong("id"))), id).stream().findFirst().orElseThrow(() -> ApiException.badRequest("El horario no existe.")); }
    private List<ScheduleSlot> scheduleSlots(long scheduleId) { return jdbc.query("SELECT * FROM schedule_slot WHERE official_schedule_id=? ORDER BY day_of_week, start_time", (rs,row)->new ScheduleSlot(rs.getLong("id"),rs.getString("day_of_week"),rs.getObject("start_time",LocalTime.class).toString(),rs.getObject("end_time",LocalTime.class).toString(),rs.getString("subject_code_text"),rs.getString("subject_text"),rs.getString("teacher_text"),rs.getString("room"),rs.getObject("course_offering_id",Long.class),rs.getObject("match_confidence",Double.class),rs.getBoolean("needs_review")), scheduleId); }
    private List<ScheduleWarning> scheduleWarnings(long scheduleId) { return jdbc.query("SELECT * FROM schedule_parse_warning WHERE official_schedule_id=? ORDER BY id", (rs,row)->new ScheduleWarning(rs.getLong("id"),rs.getString("warning_type"),rs.getString("message"),rs.getString("raw_value"),rs.getBoolean("resolved"),rs.getObject("resolved_by",Long.class),rs.getObject("resolved_at",LocalDateTime.class)), scheduleId); }
    private void createRoleProfile(long id, Role role, String email, Long facultyId, Long groupId, String academy) { if(role==Role.student) { if(facultyId==null||groupId==null) throw ApiException.badRequest("Un alumno requiere faculty y grupo."); StudentGroup group=requireStudentGroup(groupId); if(group.facultyId()!=facultyId) throw ApiException.badRequest("El grupo no pertenece a la faculty."); jdbc.update("INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id) VALUES (?, ?, ?, ?)",id,email.substring(0,email.indexOf('@')),facultyId,groupId); } else if(role==Role.teacher) jdbc.update("INSERT INTO teacher_profile (user_id, academic_area) VALUES (?, ?)",id,requireText(academy==null?"General":academy,"El area academica es obligatoria.")); else jdbc.update("INSERT INTO admin_profile (user_id) VALUES (?)",id); }
    private void assignStudentGroup(long studentId, Long facultyId, long groupId) { StudentGroup group=requireStudentGroup(groupId); long targetFaculty=facultyId==null?jdbc.queryForObject("SELECT faculty_id FROM student_profile WHERE user_id=?",Long.class,studentId):facultyId; if(group.facultyId()!=targetFaculty) throw ApiException.badRequest("El grupo no pertenece a la faculty seleccionada."); jdbc.update("UPDATE student_profile SET faculty_id=?, active_group_id=? WHERE user_id=?",targetFaculty,groupId,studentId); }
    private void validateOfferingReferences(long facultyId,long groupId,long periodId,long subjectId,long teacherId) { if(requireStudentGroup(groupId).facultyId()!=facultyId) throw ApiException.badRequest("La faculty de la oferta debe coincidir con la del grupo."); requirePeriod(periodId); requireSubject(subjectId); requireUserRole(teacherId,Role.teacher); }
    private long insertUser(String name,String email,String password,Role role) { return insert("INSERT INTO app_user (full_name, email, password_hash, role) VALUES (?, ?, ?, ?)",name,email,password,role.name()); }
    private long insert(String sql,Object... values) { KeyHolder keys=new GeneratedKeyHolder(); jdbc.update(connection->{var statement=connection.prepareStatement(sql,new String[]{"id"}); for(int i=0;i<values.length;i++) statement.setObject(i+1,values[i]); return statement;},keys); if(keys.getKey()==null) throw new IllegalStateException("No se pudo obtener el identificador generado."); return keys.getKey().longValue(); }
    private void appendFilter(StringBuilder where,List<Object> values,String column,Long value) { if(value!=null){where.append(" AND ").append(column).append(" = ?"); values.add(value);} }
    private String validateStudentEmail(String raw) { String email=validateInstitutionalEmail(raw); String local=email.substring(0,email.indexOf('@')); if(!local.matches("[0-9]+")) throw ApiException.badRequest("Para alumnos, el correo debe usar una matricula numerica antes de @upsin.edu.mx."); return email; }
    private int positiveOrZero(Integer value) { if(value==null) return 0; if(value<0) throw ApiException.badRequest("Los creditos no pueden ser negativos."); return value; }
    private String nullableText(String value) { return value==null||value.trim().isEmpty()?null:value.trim(); }
    private void validatePdfUpload(byte[] bytes,String filename) { if(bytes==null||bytes.length==0) throw ApiException.badRequest("Selecciona un PDF de horario."); if(bytes.length>15*1024*1024) throw ApiException.badRequest("El PDF no puede superar 15 MB."); if(filename==null||!filename.toLowerCase(Locale.ROOT).endsWith(".pdf")) throw ApiException.badRequest("El archivo debe ser PDF."); }
    private String cleanFilename(String filename) { return filename.replaceAll("[^A-Za-z0-9._ -]", "_"); }
    private String checksum(byte[] bytes) { try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(Exception e){throw new IllegalStateException(e);} }
    private Match closestOffering(ScheduleSlot slot,List<CourseOffering> offers) { String code=normalize(slot.subjectCode()); String subject=normalize(slot.subjectName()); for(CourseOffering offer:offers) if(!code.isBlank()&&!normalize(offer.subjectCode()).isBlank()&&code.equals(normalize(offer.subjectCode()))) return new Match(offer.id(),100.0); for(CourseOffering offer:offers) if(!subject.isBlank()&&(normalize(offer.subject()).contains(subject)||subject.contains(normalize(offer.subject())))) return new Match(offer.id(),85.0); return new Match(null,null); }
    private String normalize(String value) { return stripAccents(value).replaceAll("[^a-z0-9]",""); }
    private void addWarning(long scheduleId,String type,String message,String rawValue) { jdbc.update("INSERT INTO schedule_parse_warning (official_schedule_id, warning_type, message, raw_value) VALUES (?, ?, ?, ?)",scheduleId,type,message,rawValue); }
    private Set<Long> targetUsers(String type,String value) { return switch(type) { case "all" -> new LinkedHashSet<>(jdbc.query("SELECT id FROM app_user WHERE active=TRUE",(rs,row)->rs.getLong(1))); case "role" -> new LinkedHashSet<>(jdbc.query("SELECT id FROM app_user WHERE active=TRUE AND role=?",(rs,row)->rs.getLong(1),requireText(value,"El rol es obligatorio."))); case "faculty" -> new LinkedHashSet<>(jdbc.query("SELECT sp.user_id FROM student_profile sp JOIN app_user u ON u.id=sp.user_id WHERE u.active=TRUE AND sp.faculty_id=?",(rs,row)->rs.getLong(1),Long.parseLong(requireText(value,"La faculty es obligatoria.")))); case "group" -> new LinkedHashSet<>(jdbc.query("SELECT sp.user_id FROM student_profile sp JOIN app_user u ON u.id=sp.user_id WHERE u.active=TRUE AND sp.active_group_id=?",(rs,row)->rs.getLong(1),Long.parseLong(requireText(value,"El grupo es obligatorio.")))); case "user" -> Set.of(requireUser(Long.parseLong(requireText(value,"El usuario es obligatorio."))).id()); default -> throw ApiException.badRequest("Tipo de destinatario no reconocido."); }; }
    private record PendingRegistration(String name,String email,String passwordHash,String studentNumber,long facultyId,long groupId,String code,LocalDateTime expiresAt) {}
    private record Match(Long offeringId,Double confidence) {}
    private record DetectedGroup(long facultyId, long groupId) {}
    public record ScheduleImportResult(List<OfficialSchedule> schedules, List<String> warnings) {}
    public record NotificationTargetInput(String type,String value) {}
}
