package com.daino.app.service;

import static com.daino.app.service.ValidationUtils.stripAccents;
import static com.daino.app.service.JdbcInsertHelper.insert;
import static com.daino.app.service.JdbcInsertHelper.nullableText;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.model.AcademicPeriod;
import com.daino.app.model.CourseOffering;
import com.daino.app.model.Faculty;
import com.daino.app.model.OfficialSchedule;
import com.daino.app.model.Role;
import com.daino.app.model.ScheduleSlot;
import com.daino.app.model.ScheduleWarning;
import com.daino.app.model.StudentGroup;
import com.daino.app.model.Subject;
import com.daino.app.model.User;

@Service
public class ScheduleService {
    private final JdbcTemplate jdbc;
    private final AcademicService academic;
    private final UserService users;
    private final OfficialCalendarPdfParser calendarPdfParser = new OfficialCalendarPdfParser();

    public ScheduleService(JdbcTemplate jdbc, AcademicService academic, UserService users) {
        this.jdbc = jdbc;
        this.academic = academic;
        this.users = users;
    }

    public List<OfficialSchedule> visibleSchedules(Role role, long userId) {
        String where = switch (role) {
            case admin -> "";
            case student -> """
                     WHERE os.status = 'published'
                       AND os.student_group_id =
                           (SELECT active_group_id FROM student_profile WHERE user_id = ?)
                    """;
            case teacher -> """
                     WHERE os.status = 'published'
                       AND EXISTS (
                           SELECT 1 FROM course_offering co
                            WHERE co.student_group_id = os.student_group_id
                              AND co.academic_period_id = os.academic_period_id
                              AND co.teacher_user_id = ?)
                    """;
        };
        List<Long> ids = role == Role.admin
                ? jdbc.query("SELECT id FROM official_schedule ORDER BY uploaded_at DESC",
                        (rs, row) -> rs.getLong(1))
                : jdbc.query("SELECT os.id FROM official_schedule os" + where
                        + " ORDER BY os.uploaded_at DESC", (rs, row) -> rs.getLong(1), userId);
        return ids.stream().map(this::requireSchedule).toList();
    }

    public OfficialSchedule schedule(long id, Role role, long userId) {
        OfficialSchedule schedule = requireSchedule(id);
        if (role != Role.admin
                && visibleSchedules(role, userId).stream().noneMatch(item -> item.getId() == id)) {
            throw ApiException.forbidden("No tienes acceso a este horario.");
        }
        return schedule;
    }

    @Transactional
    public ScheduleImportResult uploadSchedules(Long requestedPeriodId, byte[] pdfBytes, String filename,
            long actorId) {
        validatePdfUpload(pdfBytes, filename);
        List<OfficialCalendarPdfParser.ParsedCalendar> parsedCalendars = calendarPdfParser.parseAll(pdfBytes);
        long periodId = resolvePdfPeriodId(requestedPeriodId, parsedCalendars);
        List<OfficialSchedule> schedules = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (OfficialCalendarPdfParser.ParsedCalendar parsed : parsedCalendars) {
            DetectedGroup detected = detectGroup(parsed.officialGroup(), parsed.program());
            if (detected == null) {
                warnings.add("Pagina " + parsed.sourcePage() + ": no se pudo relacionar el grupo '"
                        + parsed.officialGroup() + "'.");
                continue;
            }
            schedules.add(createParsedSchedule(detected.facultyId(), detected.groupId(), periodId,
                    pdfBytes, filename, actorId, parsed));
        }
        if (schedules.isEmpty() && warnings.isEmpty()) {
            warnings.add("No se detectaron horarios relacionables dentro del PDF.");
        }
        return new ScheduleImportResult(schedules, warnings);
    }

    @Transactional
    public OfficialSchedule uploadSchedule(long facultyId, long groupId, long periodId, byte[] pdfBytes,
            String filename, long actorId) {
        StudentGroup group = academic.requireStudentGroup(groupId);
        OfficialCalendarPdfParser.ParsedCalendar parsed = calendarPdfParser.parse(pdfBytes, group.getGroup());
        return createParsedSchedule(facultyId, groupId, periodId, pdfBytes, filename, actorId, parsed);
    }

    @Transactional
    public OfficialSchedule updateScheduleSlot(long scheduleId, long slotId, Long offeringId,
            String room) {
        requireSchedule(scheduleId);
        if (offeringId != null) {
            academic.requireOffering(offeringId);
        }
        int updated = jdbc.update("""
                UPDATE schedule_slot
                   SET course_offering_id = ?, room = COALESCE(?, room), match_confidence = ?,
                       needs_review = ?
                 WHERE id = ? AND official_schedule_id = ?
                """, offeringId, room == null || room.isBlank() ? null : room.trim(),
                offeringId == null ? null : 100.0, offeringId == null, slotId, scheduleId);
        if (updated == 0) {
            throw ApiException.badRequest("El bloque del horario no existe.");
        }
        return requireSchedule(scheduleId);
    }

    @Transactional
    public OfficialSchedule resolveScheduleWarning(long scheduleId, long warningId, long actorId) {
        int updated = jdbc.update("""
                UPDATE schedule_parse_warning
                   SET resolved=TRUE, resolved_by=?, resolved_at=CURRENT_TIMESTAMP
                 WHERE id=? AND official_schedule_id=?
                """, actorId, warningId, scheduleId);
        if (updated == 0) {
            throw ApiException.badRequest("La advertencia no existe.");
        }
        return requireSchedule(scheduleId);
    }

    @Transactional
    public OfficialSchedule publishSchedule(long scheduleId) {
        requireSchedule(scheduleId);
        int pending = count("""
                SELECT COUNT(*) FROM schedule_slot
                 WHERE official_schedule_id = ? AND needs_review = TRUE
                """, scheduleId)
                + count("""
                        SELECT COUNT(*) FROM schedule_parse_warning
                         WHERE official_schedule_id = ? AND resolved = FALSE
                        """, scheduleId);
        if (pending > 0) {
            throw ApiException.badRequest(
                    "Resuelve todas las advertencias y bloques pendientes antes de publicar.");
        }
        jdbc.update("""
                UPDATE official_schedule SET status = 'archived'
                 WHERE student_group_id =
                       (SELECT student_group_id FROM official_schedule WHERE id = ?)
                   AND academic_period_id =
                       (SELECT academic_period_id FROM official_schedule WHERE id = ?)
                   AND status = 'published'
                """, scheduleId, scheduleId);
        jdbc.update("""
                UPDATE official_schedule
                   SET status = 'published', published_at = CURRENT_TIMESTAMP
                 WHERE id = ?
                """, scheduleId);
        return requireSchedule(scheduleId);
    }

    @Transactional
    public OfficialSchedule archiveSchedule(long scheduleId) {
        requireSchedule(scheduleId);
        jdbc.update("UPDATE official_schedule SET status = 'archived' WHERE id = ?", scheduleId);
        return requireSchedule(scheduleId);
    }

    private OfficialSchedule createParsedSchedule(long facultyId, long groupId, long periodId,
            byte[] pdfBytes, String filename, long actorId,
            OfficialCalendarPdfParser.ParsedCalendar parsed) {
        StudentGroup group = academic.requireStudentGroup(groupId);
        if (group.getFacultyId() != facultyId) {
            throw ApiException.badRequest(
                    "El grupo detectado no pertenece a la faculty detectada.");
        }
        academic.requirePeriod(periodId);
        jdbc.update("""
                DELETE FROM official_schedule
                 WHERE student_group_id = ? AND academic_period_id = ?
                """, groupId, periodId);
        long scheduleId = insert(jdbc, """
                INSERT INTO official_schedule
                    (student_group_id, academic_period_id, status, source_filename, source_checksum,
                     source_page, source_page_count, uploaded_by)
                VALUES (?, ?, 'draft', ?, ?, ?, ?, ?)
                """, groupId, periodId, cleanFilename(filename), checksum(pdfBytes), parsed.sourcePage(),
                parsed.sourcePageCount(), actorId);
        ensureOfferingsFromPdf(parsed.slots(), facultyId, groupId, periodId);
        List<CourseOffering> offerings = academic.courseOfferings(Role.admin, actorId, facultyId, groupId,
                periodId, null, null);
        int unmatchedSlots = 0;
        for (ScheduleSlot slot : parsed.slots()) {
            Match match = closestOffering(slot, offerings);
            insert(jdbc, """
                    INSERT INTO schedule_slot
                        (official_schedule_id, day_of_week, start_time, end_time, subject_text,
                         subject_code_text, teacher_text, room, course_offering_id, match_confidence,
                         needs_review)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, scheduleId, slot.getDay(), LocalTime.parse(slot.getStartTime()),
                    LocalTime.parse(slot.getEndTime()), slot.getSubjectName(), nullableText(slot.getSubjectCode()),
                    nullableText(slot.getTeacher()), nullableText(slot.getRoom()), match.offeringId(),
                    match.confidence(), match.offeringId() == null);
            if (match.offeringId() == null) {
                unmatchedSlots++;
            }
        }
        if (unmatchedSlots > 0) {
            addWarning(scheduleId, "unmatched_slots",
                    unmatchedSlots + " bloques quedaron sin oferta academica relacionada.",
                    "Revisar bloques marcados en el horario.");
        }
        for (String warning : parsed.warnings()) {
            addWarning(scheduleId, "parser", warning, null);
        }
        return requireSchedule(scheduleId);
    }

    private long resolvePdfPeriodId(Long requestedPeriodId,
            List<OfficialCalendarPdfParser.ParsedCalendar> parsedCalendars) {
        if (requestedPeriodId != null && requestedPeriodId > 0) {
            return academic.requirePeriod(requestedPeriodId).getId();
        }
        List<AcademicPeriod> periods = academic.academicPeriods();
        for (OfficialCalendarPdfParser.ParsedCalendar parsed : parsedCalendars) {
            AcademicPeriod detected = matchAcademicPeriod(parsed.period(), periods);
            if (detected != null) {
                return detected.getId();
            }
        }
        return academic.currentAcademicPeriod().getId();
    }

    private AcademicPeriod matchAcademicPeriod(String rawPeriod, List<AcademicPeriod> periods) {
        String normalized = normalize(rawPeriod == null ? "" : rawPeriod);
        if (normalized.isBlank()) {
            return null;
        }
        Integer year = null;
        Matcher yearMatcher = Pattern.compile("\\b(20\\d{2})\\b")
                .matcher(rawPeriod == null ? "" : rawPeriod);
        if (yearMatcher.find()) {
            year = Integer.parseInt(yearMatcher.group(1));
        }
        String code = null;
        if (normalized.contains("enero") || normalized.contains("january")
                || normalized.contains("abril") || normalized.contains("april")) {
            code = "JAN_APR";
        } else if (normalized.contains("mayo") || normalized.contains("may")
                || normalized.contains("agosto") || normalized.contains("august")) {
            code = "MAY_AUG";
        } else if (normalized.contains("septiembre") || normalized.contains("september")
                || normalized.contains("diciembre") || normalized.contains("december")) {
            code = "SEP_DEC";
        }
        if (code == null) {
            return null;
        }
        final Integer detectedYear = year;
        final String detectedCode = code;
        return periods.stream()
                .filter(period -> detectedYear == null || period.getYear() == detectedYear)
                .filter(period -> period.getCode().equalsIgnoreCase(detectedCode))
                .findFirst()
                .orElseGet(() -> periods.stream()
                        .filter(period -> period.getCode().equalsIgnoreCase(detectedCode))
                        .findFirst().orElse(null));
    }

    private DetectedGroup detectGroup(String rawOfficialGroup, String program) {
        String value = rawOfficialGroup == null ? ""
                : rawOfficialGroup.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9-]", "");
        Matcher matcher = Pattern.compile("^([A-Z]+)([1-9])-([1-5])$").matcher(value);
        if (!matcher.matches()) {
            return null;
        }
        String acronym = matcher.group(1);
        int term = Integer.parseInt(matcher.group(2));
        int section = Integer.parseInt(matcher.group(3));
        Faculty faculty = academic.faculties().stream()
                .filter(item -> item.getAcronym().equalsIgnoreCase(acronym)).findFirst().orElse(null);
        if (faculty == null && acronym.equals("TI")) {
            faculty = academic.faculties().stream()
                    .filter(item -> item.getAcronym().equalsIgnoreCase("TIID"))
                    .findFirst().orElse(null);
        }
        if (faculty == null && program != null && !program.isBlank()) {
            String normalizedProgram = normalize(program);
            faculty = academic.faculties().stream().filter(item -> {
                String normalizedName = normalize(item.getName());
                return normalizedName.contains(normalizedProgram)
                        || normalizedProgram.contains(normalizedName);
            }).findFirst().orElse(null);
        }
        if (faculty == null) {
            return null;
        }
        StudentGroup group = academic.studentGroups(faculty.getId()).stream()
                .filter(item -> item.getSection() == section && item.getTerm() == term)
                .findFirst().orElse(null);
        return group == null ? null : new DetectedGroup(faculty.getId(), group.getId());
    }

    private void ensureOfferingsFromPdf(List<ScheduleSlot> slots, long facultyId, long groupId,
            long periodId) {
        List<Subject> availableSubjects = academic.subjects();
        List<User> availableTeachers = users.users().stream()
                .filter(item -> item.getRole() == Role.teacher).toList();
        Set<Long> offeredSubjectIds = new HashSet<>(jdbc.query("""
                SELECT subject_id FROM course_offering
                 WHERE faculty_id=? AND student_group_id=? AND academic_period_id=?
                """, (rs, row) -> rs.getLong(1), facultyId, groupId, periodId));
        for (ScheduleSlot slot : slots) {
            Subject subject = availableSubjects.stream()
                    .filter(item -> !normalize(slot.getSubjectCode()).isBlank()
                            && normalize(slot.getSubjectCode()).equals(normalize(item.getCode())))
                    .findFirst()
                    .orElseGet(() -> availableSubjects.stream()
                            .filter(item -> !normalize(slot.getSubjectName()).isBlank()
                                    && (normalize(item.getName()).contains(normalize(slot.getSubjectName()))
                                            || normalize(slot.getSubjectName())
                                                    .contains(normalize(item.getName()))))
                            .findFirst().orElse(null));
            User teacher = availableTeachers.stream()
                    .filter(item -> !normalize(slot.getTeacher()).isBlank()
                            && normalize(slot.getTeacher()).contains(normalize(item.getName())))
                    .findFirst().orElse(null);
            if (subject == null || teacher == null) {
                continue;
            }
            if ((subject.getCode() == null || subject.getCode().isBlank())
                    && slot.getSubjectCode() != null && !slot.getSubjectCode().isBlank()) {
                jdbc.update("UPDATE subject SET code=? WHERE id=?", slot.getSubjectCode().trim(),
                        subject.getId());
            }
            if (offeredSubjectIds.add(subject.getId())) {
                jdbc.update("""
                        INSERT INTO course_offering
                            (faculty_id, student_group_id, academic_period_id, subject_id,
                             teacher_user_id)
                        VALUES (?, ?, ?, ?, ?)
                        """, facultyId, groupId, periodId, subject.getId(), teacher.getId());
            }
        }
    }

    private OfficialSchedule requireSchedule(long id) {
        return jdbc.query("""
                SELECT os.*, sg.label, ap.name period
                  FROM official_schedule os
                  JOIN student_group sg ON sg.id=os.student_group_id
                  JOIN academic_period ap ON ap.id=os.academic_period_id
                 WHERE os.id=?
                """, (rs, row) -> new OfficialSchedule(rs.getLong("id"),
                rs.getLong("student_group_id"), rs.getString("label"),
                rs.getLong("academic_period_id"), rs.getString("period"), rs.getString("status"),
                rs.getString("source_filename"),
                rs.getObject("source_page", Integer.class) == null ? 0 : rs.getInt("source_page"),
                rs.getObject("source_page_count", Integer.class) == null ? 0
                        : rs.getInt("source_page_count"),
                rs.getObject("uploaded_at", LocalDateTime.class), rs.getObject("uploaded_by", Long.class),
                rs.getObject("published_at", LocalDateTime.class), scheduleSlots(rs.getLong("id")),
                scheduleWarnings(rs.getLong("id"))), id).stream().findFirst()
                .orElseThrow(() -> ApiException.badRequest("El horario no existe."));
    }

    private List<ScheduleSlot> scheduleSlots(long scheduleId) {
        return jdbc.query("""
                SELECT * FROM schedule_slot
                 WHERE official_schedule_id=?
                 ORDER BY day_of_week, start_time
                """, (rs, row) -> new ScheduleSlot(rs.getLong("id"), rs.getString("day_of_week"),
                rs.getObject("start_time", LocalTime.class).toString(),
                rs.getObject("end_time", LocalTime.class).toString(),
                rs.getString("subject_code_text"), rs.getString("subject_text"),
                rs.getString("teacher_text"), rs.getString("room"),
                rs.getObject("course_offering_id", Long.class),
                rs.getObject("match_confidence", Double.class), rs.getBoolean("needs_review")),
                scheduleId);
    }

    private List<ScheduleWarning> scheduleWarnings(long scheduleId) {
        return jdbc.query("""
                SELECT * FROM schedule_parse_warning
                 WHERE official_schedule_id=?
                 ORDER BY id
                """, (rs, row) -> new ScheduleWarning(rs.getLong("id"),
                rs.getString("warning_type"), rs.getString("message"), rs.getString("raw_value"),
                rs.getBoolean("resolved"), rs.getObject("resolved_by", Long.class),
                rs.getObject("resolved_at", LocalDateTime.class)), scheduleId);
    }

    private Match closestOffering(ScheduleSlot slot, List<CourseOffering> offerings) {
        String code = normalize(slot.getSubjectCode());
        String subject = normalize(slot.getSubjectName());
        for (CourseOffering offering : offerings) {
            if (!code.isBlank() && !normalize(offering.getSubjectCode()).isBlank()
                    && code.equals(normalize(offering.getSubjectCode()))) {
                return new Match(offering.getId(), 100.0);
            }
        }
        for (CourseOffering offering : offerings) {
            if (!subject.isBlank() && (normalize(offering.getSubject()).contains(subject)
                    || subject.contains(normalize(offering.getSubject())))) {
                return new Match(offering.getId(), 85.0);
            }
        }
        return new Match(null, null);
    }

    private void addWarning(long scheduleId, String type, String message, String rawValue) {
        jdbc.update("""
                INSERT INTO schedule_parse_warning
                    (official_schedule_id, warning_type, message, raw_value)
                VALUES (?, ?, ?, ?)
                """, scheduleId, type, message, rawValue);
    }

    private void validatePdfUpload(byte[] bytes, String filename) {
        if (bytes == null || bytes.length == 0) {
            throw ApiException.badRequest("Selecciona un PDF de horario.");
        }
        if (bytes.length > 15 * 1024 * 1024) {
            throw ApiException.badRequest("El PDF no puede superar 15 MB.");
        }
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw ApiException.badRequest("El archivo debe ser PDF.");
        }
    }

    private int count(String sql, long id) {
        Integer result = jdbc.queryForObject(sql, Integer.class, id);
        return result == null ? 0 : result;
    }

    private String cleanFilename(String filename) {
        return filename.replaceAll("[^A-Za-z0-9._ -]", "_");
    }

    private String checksum(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String normalize(String value) {
        return stripAccents(value).replaceAll("[^a-z0-9]", "");
    }

    private record Match(Long offeringId, Double confidence) {
    }

    private record DetectedGroup(long facultyId, long groupId) {
    }

    public record ScheduleImportResult(List<OfficialSchedule> schedules, List<String> warnings) {
    }
}
