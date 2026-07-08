package com.daino.app.store;

import static com.daino.app.common.ValidationUtils.CAREERS;
import static com.daino.app.common.ValidationUtils.normalizeName;
import static com.daino.app.common.ValidationUtils.requireText;
import static com.daino.app.common.ValidationUtils.stripAccents;
import static com.daino.app.common.ValidationUtils.validateCareer;
import static com.daino.app.common.ValidationUtils.validateFullName;
import static com.daino.app.common.ValidationUtils.validateInstitutionalEmail;
import static com.daino.app.common.ValidationUtils.validateStrongPassword;
import static com.daino.app.common.ValidationUtils.validateVerificationCode;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.daino.app.common.ApiException;
import com.daino.app.domain.CalendarEvent;
import com.daino.app.domain.CourseGroup;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.EventType;
import com.daino.app.domain.Faculty;
import com.daino.app.domain.NotificationItem;
import com.daino.app.domain.Role;
import com.daino.app.domain.Subject;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.domain.User;
import com.daino.app.domain.UserNote;

@Service
public class DainoStore {

    private final Map<Long, User> users = new LinkedHashMap<>();
    private final Map<Long, Subject> subjects = new LinkedHashMap<>();
    private final Map<Long, CourseGroup> groups = new LinkedHashMap<>();
    private final List<Enrollment> enrollments = new ArrayList<>();
    private final Map<Long, CalendarEvent> events = new LinkedHashMap<>();
    private final Map<Long, UserNote> notes = new LinkedHashMap<>();
    private final Map<Long, Faculty> faculties = new LinkedHashMap<>();
    private final Map<Long, NotificationItem> notifications = new LinkedHashMap<>();
    private final Map<String, User> pendingRegistrations = new LinkedHashMap<>();
    private final Map<Long, TeacherProfile> teacherExtras = new LinkedHashMap<>();

    private long nextUserId = 8;
    private long nextSubjectId = 15;
    private long nextGroupId = 9;
    private long nextEventId = 6;
    private long nextNoteId = 2;
    private long nextFacultyId = 3;
    public DainoStore() {
        seed();
    }

    public synchronized List<String> careers() {
        return CAREERS;
    }

    public synchronized List<User> users() {
        return List.copyOf(users.values());
    }

    public synchronized List<Subject> subjects() {
        return List.copyOf(subjects.values());
    }

    public synchronized List<CourseGroup> groups() {
        return List.copyOf(groups.values());
    }

    public synchronized List<Enrollment> enrollments() {
        return List.copyOf(enrollments);
    }

    public synchronized List<CalendarEvent> events() {
        return events.values().stream().sorted(Comparator.comparing(CalendarEvent::date)).toList();
    }

    public synchronized List<UserNote> notes() {
        return notes.values().stream().sorted(Comparator.comparing(UserNote::date)).toList();
    }

    public synchronized List<Faculty> faculties() {
        return List.copyOf(faculties.values());
    }

    public synchronized List<NotificationItem> notifications() {
        return notifications.values().stream().sorted(Comparator.comparing(NotificationItem::id)).toList();
    }

    public synchronized List<TeacherProfile> teachers() {
        return users.values().stream()
                .filter(user -> user.role() == Role.teacher)
                .map(this::teacherProfileFor)
                .toList();
    }

    public synchronized User login(String rawEmail, String password) {
        String email = validateInstitutionalEmail(rawEmail);
        User user = users.values().stream()
                .filter(candidate -> candidate.email().equalsIgnoreCase(email))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("Correo o contraseña incorrectos."));
        if (!Objects.equals(user.password(), password)) {
            throw ApiException.badRequest("Correo o contraseña incorrectos.");
        }
        if (!user.active()) {
            throw ApiException.forbidden("La cuenta está inactiva.");
        }
        return user;
    }

    public synchronized User startRegistration(String rawName, String rawEmail, String password, String confirmPassword) {
        validateFullName(rawName);
        String name = normalizeName(rawName);
        String email = validateInstitutionalEmail(rawEmail);
        validateStrongPassword(password);
        if (!Objects.equals(password, confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        ensureEmailAvailable(email, null);

        User pending = new User(nextUserId, name, email, password, Role.student,
                String.valueOf(System.currentTimeMillis()).substring(3), "", null, null, true);
        pendingRegistrations.put(email, pending);
        return pending;
    }

    public synchronized User verifyRegistration(String rawEmail, String code) {
        String email = validateInstitutionalEmail(rawEmail);
        validateVerificationCode(code);
        User pending = pendingRegistrations.remove(email);
        if (pending == null) {
            throw ApiException.notFound("No hay un registro pendiente para ese correo.");
        }
        ensureEmailAvailable(email, null);
        User created = new User(nextUserId++, pending.name(), pending.email(), pending.password(), pending.role(),
                pending.studentNumber(), pending.career(), pending.term(), pending.academy(), pending.active());
        users.put(created.id(), created);
        return created;
    }

    public synchronized User resetPassword(String rawEmail, String code, String newPassword, String confirmPassword) {
        String email = validateInstitutionalEmail(rawEmail);
        validateVerificationCode(code);
        validateStrongPassword(newPassword);
        if (!Objects.equals(newPassword, confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        User user = users.values().stream()
                .filter(candidate -> candidate.email().equalsIgnoreCase(email))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("No existe una cuenta con ese correo."));
        User updated = user.withPassword(newPassword);
        users.put(updated.id(), updated);
        return updated;
    }

    public synchronized User createUser(String rawName, String rawEmail, Role role) {
        validateFullName(rawName);
        String name = normalizeName(rawName);
        String email = validateInstitutionalEmail(rawEmail);
        ensureEmailAvailable(email, null);
        long id = nextUserId++;
        String studentNumber = role == Role.student ? String.valueOf(System.currentTimeMillis()).substring(3) : null;
        User created = new User(id, name, email, "Temporal123", role, studentNumber, "", null,
                role == Role.teacher ? "Sin academia" : null, true);
        users.put(created.id(), created);
        if (role == Role.teacher) {
            teacherExtras.put(id, new TeacherProfile(id, name, email, created.academy(), List.of(), List.of(), "", "", true));
        }
        return created;
    }

    public synchronized User updateUser(long id, String rawName, String rawEmail, Boolean active) {
        User current = requireUser(id);
        validateFullName(rawName);
        String name = normalizeName(rawName);
        String email = validateInstitutionalEmail(rawEmail);
        ensureEmailAvailable(email, id);
        User updated = new User(current.id(), name, email, current.password(), current.role(), current.studentNumber(),
                current.career(), current.term(), current.academy(), active == null ? current.active() : active);
        users.put(id, updated);
        if (updated.role() == Role.teacher) {
            teacherExtras.put(id, mergeTeacherExtra(updated, teacherExtras.get(id)));
        }
        return updated;
    }

    public synchronized void deleteUser(long id) {
        User user = requireUser(id);
        users.remove(id);
        teacherExtras.remove(id);
        enrollments.removeIf(enrollment -> enrollment.studentId() == id);
        groups.replaceAll((groupId, group) -> Objects.equals(group.teacherId(), id)
                ? new CourseGroup(group.id(), group.subjectId(), null, group.group(), group.students())
                : group);
        if (user.role() == Role.teacher) {
            events.replaceAll((eventId, event) -> Objects.equals(event.teacherId(), id)
                    ? new CalendarEvent(event.id(), event.type(), event.title(), event.date(), event.time(), event.creator(),
                            event.groupId(), event.subjectId(), null, event.room())
                    : event);
        }
    }

    public synchronized User updateProfile(long userId, String rawName, String rawEmail) {
        return updateUser(userId, rawName, rawEmail, null);
    }

    public synchronized User changePassword(long userId, String currentPassword, String newPassword, String confirmPassword) {
        User current = requireUser(userId);
        if (!Objects.equals(current.password(), currentPassword)) {
            throw ApiException.badRequest("La contraseña actual no es correcta.");
        }
        validateStrongPassword(newPassword);
        if (!Objects.equals(newPassword, confirmPassword)) {
            throw ApiException.badRequest("Las contraseñas no coinciden.");
        }
        User updated = current.withPassword(newPassword);
        users.put(userId, updated);
        return updated;
    }

    public synchronized List<Subject> filterSubjects(String career, boolean mineOnly, Long studentId) {
        Set<Long> mySubjectIds = mineOnly ? enrolledSubjectIds(requireStudentId(studentId)) : Set.of();
        return subjects.values().stream()
                .filter(subject -> career == null || career.isBlank() || subject.career().equals(career))
                .filter(subject -> !mineOnly || mySubjectIds.contains(subject.id()))
                .toList();
    }

    public synchronized Subject createSubject(String name, String code, String career, Integer term, Integer credits, String description) {
        String subjectName = requireText(name, "El nombre de la materia es obligatorio.");
        String subjectCode = requireText(code, "La clave de la materia es obligatoria.").toUpperCase();
        String validatedCareer = validateCareer(career);
        int subjectTerm = validateTerm(term);
        int subjectCredits = credits == null ? 6 : validatePositive(credits, "Los créditos deben ser mayores a 0.");
        Subject created = new Subject(nextSubjectId++, subjectName, subjectCode, validatedCareer, subjectTerm, subjectCredits, description == null ? "" : description.trim());
        subjects.put(created.id(), created);
        return created;
    }

    public synchronized Subject updateSubject(long id, String name, String code, String career, Integer term, Integer credits, String description) {
        Subject current = requireSubject(id);
        String subjectName = name == null ? current.name() : requireText(name, "El nombre de la materia es obligatorio.");
        String subjectCode = code == null ? current.code() : requireText(code, "La clave de la materia es obligatoria.").toUpperCase();
        String newCareer = career == null || career.isBlank() ? current.career() : validateCareer(career);
        int subjectTerm = term == null ? current.term() : validateTerm(term);
        int newCredits = credits == null ? current.credits() : validatePositive(credits, "Los créditos deben ser mayores a 0.");
        String desc = description == null ? current.description() : description.trim();
        Subject updated = new Subject(id, subjectName, subjectCode, newCareer, subjectTerm, newCredits, desc);
        subjects.put(id, updated);
        return updated;
    }

    public synchronized void deleteSubject(long id) {
        requireSubject(id);
        subjects.remove(id);
        groups.values().removeIf(group -> group.subjectId() == id);
        enrollments.removeIf(enrollment -> enrollment.subjectId() == id);
        events.values().removeIf(event -> Objects.equals(event.subjectId(), id));
    }

    public synchronized List<TeacherProfile> filterTeachers(String subject, String career, boolean mineOnly, Long studentId) {
        Set<Long> myTeacherIds = mineOnly ? enrolledTeacherIds(requireStudentId(studentId)) : Set.of();
        return teachers().stream()
                .filter(teacher -> subject == null || subject.isBlank() || teacher.subjects().contains(subject))
                .filter(teacher -> career == null || career.isBlank() || teacher.careers().contains(career))
                .filter(teacher -> !mineOnly || myTeacherIds.contains(teacher.id()))
                .toList();
    }

    public synchronized TeacherProfile updateTeacher(long id, String rawName, String rawEmail, String academy, String bio, String phone) {
        User current = requireUser(id);
        if (current.role() != Role.teacher) {
            throw ApiException.badRequest("El usuario no es profesor.");
        }
        User updated = updateUser(id, rawName, rawEmail, current.active());
        User withAcademy = new User(updated.id(), updated.name(), updated.email(), updated.password(), updated.role(),
                updated.studentNumber(), updated.career(), updated.term(), requireText(academy, "La academia es obligatoria."), updated.active());
        users.put(id, withAcademy);
        TeacherProfile merged = mergeTeacherExtra(withAcademy, new TeacherProfile(id, withAcademy.name(), withAcademy.email(),
                withAcademy.academy(), List.of(), List.of(), bio, phone, withAcademy.active()));
        teacherExtras.put(id, merged);
        return teacherProfileFor(withAcademy);
    }

    public synchronized TeacherProfile createTeacher(String rawName, String rawEmail, String academy) {
        User user = createUser(rawName, rawEmail, Role.teacher);
        User withAcademy = new User(user.id(), user.name(), user.email(), user.password(), user.role(), user.studentNumber(),
                user.career(), user.term(), requireText(academy, "La academia es obligatoria."), user.active());
        users.put(user.id(), withAcademy);
        teacherExtras.put(user.id(), new TeacherProfile(user.id(), user.name(), user.email(), withAcademy.academy(), List.of(), List.of(), "", "", true));
        return teacherProfileFor(withAcademy);
    }

    public synchronized Enrollment saveEnrollment(long studentId, long subjectId, long groupId, String career) {
        User student = requireStudent(studentId);
        Subject subject = requireSubject(subjectId);
        String validatedCareer = validateCareer(career);
        CourseGroup targetGroup = requireGroup(groupId);
        if (targetGroup.subjectId() != subjectId) {
            throw ApiException.badRequest("El grupo seleccionado no pertenece a la materia.");
        }

        Optional<Enrollment> current = enrollments.stream()
                .filter(enrollment -> enrollment.studentId() == studentId && enrollment.subjectId() == subjectId)
                .findFirst();
        current.ifPresent(existing -> {
            if (existing.groupId() != null && existing.groupId() != groupId) {
                changeGroupCount(existing.groupId(), -1);
            }
            enrollments.remove(existing);
        });
        if (current.isEmpty() || current.get().groupId() == null || current.get().groupId() != groupId) {
            changeGroupCount(groupId, 1);
        }

        Enrollment saved = new Enrollment(studentId, subjectId, groupId, validatedCareer);
        enrollments.add(saved);
        users.put(studentId, student.withAcademicData(validatedCareer, subject.term()));
        return saved;
    }

    public synchronized void deleteEnrollment(long studentId, long subjectId) {
        requireStudent(studentId);
        requireSubject(subjectId);
        Enrollment existing = enrollments.stream()
                .filter(enrollment -> enrollment.studentId() == studentId && enrollment.subjectId() == subjectId)
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("El alumno no está inscrito en esa materia."));
        if (existing.groupId() != null) {
            changeGroupCount(existing.groupId(), -1);
        }
        enrollments.remove(existing);
    }

    public synchronized List<Enrollment> enrollmentsForStudent(long studentId) {
        requireStudent(studentId);
        return enrollments.stream().filter(enrollment -> enrollment.studentId() == studentId).toList();
    }

    public synchronized CalendarEvent createEvent(EventType type, String title, LocalDate date, LocalTime time, Long groupId,
            String room, long actorId, Role actorRole) {
        User actor = requireUser(actorId);
        assertActorRole(actor, actorRole);
        if (actor.role() == Role.student) {
            throw ApiException.forbidden("Los alumnos no pueden crear eventos.");
        }
        EventParts parts = validateEventParts(type, title, date, time, groupId, room, actor);
        CalendarEvent created = new CalendarEvent(nextEventId++, type, parts.title(), parts.date(), parts.time(), actor.name(),
                parts.groupId(), parts.subjectId(), parts.teacherId(), parts.room());
        events.put(created.id(), created);
        return created;
    }

    public synchronized CalendarEvent updateEvent(long id, EventType type, String title, LocalDate date, LocalTime time, Long groupId,
            String room, long actorId, Role actorRole) {
        CalendarEvent current = requireEvent(id);
        User actor = requireUser(actorId);
        assertActorRole(actor, actorRole);
        if (actor.role() == Role.student) {
            throw ApiException.forbidden("Los alumnos no pueden editar eventos.");
        }
        if (actor.role() == Role.teacher && !eventBelongsToTeacher(current, actor.id())) {
            throw ApiException.forbidden("Solo puedes editar eventos de tus grupos.");
        }
        EventParts parts = validateEventParts(type == null ? current.type() : type, title, date, time, groupId, room, actor);
        CalendarEvent updated = new CalendarEvent(id, type == null ? current.type() : type, parts.title(), parts.date(), parts.time(),
                current.creator(), parts.groupId(), parts.subjectId(), parts.teacherId(), parts.room());
        events.put(id, updated);
        return updated;
    }

    public synchronized void deleteEvent(long id, long actorId, Role actorRole) {
        CalendarEvent event = requireEvent(id);
        User actor = requireUser(actorId);
        assertActorRole(actor, actorRole);
        if (actor.role() == Role.student) {
            throw ApiException.forbidden("Los alumnos no pueden eliminar eventos.");
        }
        if (actor.role() == Role.teacher && !eventBelongsToTeacher(event, actor.id())) {
            throw ApiException.forbidden("Solo puedes eliminar eventos de tus grupos.");
        }
        events.remove(id);
    }

    public synchronized List<CalendarEvent> visibleEvents(Role role, Long userId) {
        if (role == Role.admin) {
            return events();
        }
        User user = requireUser(requireUserId(userId));
        assertActorRole(user, role);
        return events.values().stream()
                .filter(event -> role == Role.teacher
                        ? event.type() == EventType.notice || eventBelongsToTeacher(event, user.id())
                        : event.type() == EventType.notice || eventVisibleToStudent(event, user.id()))
                .sorted(Comparator.comparing(CalendarEvent::date))
                .toList();
    }

    public synchronized UserNote createNote(long userId, String title, LocalDate date, LocalTime time, String info) {
        requireUser(userId);
        UserNote created = new UserNote(nextNoteId++, userId, requireText(title, "El título de la nota es obligatorio."),
                requireDate(date), time == null ? LocalTime.of(9, 0) : time, info == null ? "" : info.trim());
        notes.put(created.id(), created);
        return created;
    }

    public synchronized UserNote updateNote(long id, long userId, String title, LocalDate date, LocalTime time, String info) {
        UserNote current = requireNote(id);
        if (current.userId() != userId) {
            throw ApiException.forbidden("Solo puedes editar tus propias notas.");
        }
        UserNote updated = new UserNote(id, userId, requireText(title, "El título de la nota es obligatorio."),
                requireDate(date), time == null ? current.time() : time, info == null ? current.info() : info.trim());
        notes.put(id, updated);
        return updated;
    }

    public synchronized void deleteNote(long id, long userId) {
        UserNote current = requireNote(id);
        if (current.userId() != userId) {
            throw ApiException.forbidden("Solo puedes eliminar tus propias notas.");
        }
        notes.remove(id);
    }

    public synchronized List<UserNote> notesForUser(long userId) {
        requireUser(userId);
        return notes.values().stream()
                .filter(note -> note.userId() == userId)
                .sorted(Comparator.comparing(UserNote::date))
                .toList();
    }

    public synchronized Faculty createFaculty(String name) {
        Faculty created = new Faculty(nextFacultyId++, requireText(name, "El nombre de la facultad es obligatorio."));
        faculties.put(created.id(), created);
        return created;
    }

    public synchronized Faculty updateFaculty(long id, String name) {
        requireFaculty(id);
        Faculty updated = new Faculty(id, requireText(name, "El nombre de la facultad es obligatorio."));
        faculties.put(id, updated);
        return updated;
    }

    public synchronized void deleteFaculty(long id) {
        requireFaculty(id);
        faculties.remove(id);
    }

    public synchronized NotificationItem openNotification(long id) {
        NotificationItem current = requireNotification(id);
        NotificationItem updated = current.withRead(true);
        notifications.put(id, updated);
        return updated;
    }

    public synchronized void markAllNotificationsRead() {
        notifications.replaceAll((id, notification) -> notification.withRead(true));
    }

    private EventParts validateEventParts(EventType type, String title, LocalDate date, LocalTime time, Long groupId, String room, User actor) {
        if (type == null) {
            throw ApiException.badRequest("El tipo de evento es obligatorio.");
        }
        String eventTitle = requireText(title, "El nombre del evento es obligatorio.");
        LocalDate eventDate = requireDate(date);
        String eventRoom = room == null ? "" : room.trim();
        if (eventRoom.length() > 50) {
            throw ApiException.badRequest("El salón no puede superar los 50 caracteres.");
        }

        CourseGroup group = null;
        Long subjectId = null;
        Long teacherId = actor.role() == Role.teacher ? actor.id() : null;
        if (groupId != null) {
            group = requireGroup(groupId);
            subjectId = group.subjectId();
            teacherId = group.teacherId();
            if (actor.role() == Role.teacher && !Objects.equals(group.teacherId(), actor.id())) {
                throw ApiException.forbidden("Solo puedes publicar eventos en tus grupos.");
            }
        } else if (type == EventType.event && actor.role() == Role.teacher) {
            throw ApiException.badRequest("Selecciona el grupo y materia del evento.");
        }
        return new EventParts(eventTitle, eventDate, time, group == null ? null : group.id(), subjectId, teacherId, eventRoom);
    }

    private boolean eventBelongsToTeacher(CalendarEvent event, long teacherId) {
        if (event.type() != EventType.event) {
            return false;
        }
        if (event.teacherId() != null && event.teacherId() != teacherId) {
            return false;
        }
        CourseGroup group = eventGroup(event);
        if (group != null) {
            return Objects.equals(group.teacherId(), teacherId);
        }
        Subject subject = eventSubject(event);
        return subject != null && groups.values().stream()
                .anyMatch(groupCandidate -> Objects.equals(groupCandidate.teacherId(), teacherId)
                        && groupCandidate.subjectId() == subject.id());
    }

    private boolean eventVisibleToStudent(CalendarEvent event, long userId) {
        if (event.type() != EventType.event) {
            return false;
        }
        List<Enrollment> studentEnrollments = enrollments.stream()
                .filter(enrollment -> enrollment.studentId() == userId)
                .toList();
        if (event.groupId() != null) {
            CourseGroup group = eventGroup(event);
            return studentEnrollments.stream()
                    .anyMatch(enrollment -> Objects.equals(enrollment.groupId(), event.groupId())
                            || (enrollment.groupId() == null && group != null && enrollment.subjectId() == group.subjectId()));
        }
        if (event.subjectId() != null) {
            return studentEnrollments.stream().anyMatch(enrollment -> enrollment.subjectId() == event.subjectId());
        }
        Subject subject = eventSubject(event);
        return subject == null || studentEnrollments.stream().anyMatch(enrollment -> enrollment.subjectId() == subject.id());
    }

    private CourseGroup eventGroup(CalendarEvent event) {
        if (event.groupId() != null) {
            return groups.get(event.groupId());
        }
        String title = stripAccents(event.title());
        return groups.values().stream()
                .filter(group -> {
                    Subject subject = subjects.get(group.subjectId());
                    return subject != null
                            && title.contains(stripAccents(group.group()))
                            && title.contains(stripAccents(subject.name()));
                })
                .findFirst()
                .orElse(null);
    }

    private Subject eventSubject(CalendarEvent event) {
        if (event.subjectId() != null) {
            return subjects.get(event.subjectId());
        }
        CourseGroup group = eventGroup(event);
        if (group != null) {
            return subjects.get(group.subjectId());
        }
        String title = stripAccents(event.title());
        return subjects.values().stream()
                .filter(subject -> title.contains(stripAccents(subject.name())))
                .findFirst()
                .orElse(null);
    }

    private Set<Long> enrolledSubjectIds(long studentId) {
        return enrollments.stream()
                .filter(enrollment -> enrollment.studentId() == studentId)
                .map(Enrollment::subjectId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Long> enrolledTeacherIds(long studentId) {
        Set<Long> ids = new LinkedHashSet<>();
        enrollments.stream()
                .filter(enrollment -> enrollment.studentId() == studentId)
                .forEach(enrollment -> groups.values().stream()
                        .filter(group -> group.subjectId() == enrollment.subjectId()
                                && (enrollment.groupId() == null || group.id() == enrollment.groupId()))
                        .map(CourseGroup::teacherId)
                        .filter(Objects::nonNull)
                        .forEach(ids::add));
        return ids;
    }

    private TeacherProfile teacherProfileFor(User user) {
        TeacherProfile extra = teacherExtras.get(user.id());
        return mergeTeacherExtra(user, extra);
    }

    private TeacherProfile mergeTeacherExtra(User user, TeacherProfile extra) {
        List<CourseGroup> teacherGroups = groups.values().stream()
                .filter(group -> Objects.equals(group.teacherId(), user.id()))
                .toList();
        List<String> careers = teacherGroups.stream()
                .map(group -> subjects.get(group.subjectId()))
                .filter(Objects::nonNull)
                .map(Subject::career)
                .distinct()
                .toList();
        List<String> subjectNames = teacherGroups.stream()
                .map(group -> subjects.get(group.subjectId()))
                .filter(Objects::nonNull)
                .map(Subject::name)
                .distinct()
                .toList();
        return new TeacherProfile(user.id(), user.name(), user.email(), user.academy(),
                careers, subjectNames, extra == null ? "" : extra.bio(), extra == null ? "" : extra.phone(), user.active());
    }

    private void changeGroupCount(long groupId, int delta) {
        CourseGroup group = requireGroup(groupId);
        groups.put(groupId, group.withStudentDelta(delta));
    }

    private User requireUser(long id) {
        User user = users.get(id);
        if (user == null) {
            throw ApiException.notFound("El usuario no existe.");
        }
        return user;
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

    private long requireStudentId(Long studentId) {
        if (studentId == null) {
            throw ApiException.badRequest("El id del alumno es obligatorio para este filtro.");
        }
        requireStudent(studentId);
        return studentId;
    }

    private long requireUserId(Long userId) {
        if (userId == null) {
            throw ApiException.badRequest("El id del usuario es obligatorio.");
        }
        return userId;
    }

    private Subject requireSubject(long id) {
        Subject subject = subjects.get(id);
        if (subject == null) {
            throw ApiException.notFound("La materia no existe.");
        }
        return subject;
    }

    private CourseGroup requireGroup(long id) {
        CourseGroup group = groups.get(id);
        if (group == null) {
            throw ApiException.notFound("El grupo no existe.");
        }
        return group;
    }

    private CalendarEvent requireEvent(long id) {
        CalendarEvent event = events.get(id);
        if (event == null) {
            throw ApiException.notFound("El evento no existe.");
        }
        return event;
    }

    private UserNote requireNote(long id) {
        UserNote note = notes.get(id);
        if (note == null) {
            throw ApiException.notFound("La nota no existe.");
        }
        return note;
    }

    private Faculty requireFaculty(long id) {
        Faculty faculty = faculties.get(id);
        if (faculty == null) {
            throw ApiException.notFound("La facultad no existe.");
        }
        return faculty;
    }

    private NotificationItem requireNotification(long id) {
        NotificationItem notification = notifications.get(id);
        if (notification == null) {
            throw ApiException.notFound("La notificación no existe.");
        }
        return notification;
    }

    private void ensureEmailAvailable(String email, Long currentUserId) {
        boolean exists = users.values().stream()
                .anyMatch(user -> user.email().equalsIgnoreCase(email) && !Objects.equals(user.id(), currentUserId));
        if (exists) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo.");
        }
    }

    private void assertActorRole(User actor, Role role) {
        if (actor.role() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "El rol enviado no coincide con el usuario.");
        }
    }

    private int validateTerm(Integer term) {
        if (term == null || term < 1 || term > 9) {
            throw ApiException.badRequest("El cuatrimestre debe estar entre 1 y 9.");
        }
        return term;
    }

    private int validatePositive(Integer value, String message) {
        if (value == null || value < 1) {
            throw ApiException.badRequest(message);
        }
        return value;
    }

    private LocalDate requireDate(LocalDate date) {
        if (date == null) {
            throw ApiException.badRequest("Selecciona una fecha.");
        }
        return date;
    }

    private void seed() {
        users.put(1L, new User(1, "Ana Pérez", "ana.perez@upsin.edu.mx", "Alumno123", Role.student, "2023500378",
                "Tecnologías de la Información e Innovación Digital", 3, null, true));
        users.put(2L, new User(2, "Luis García", "luis.garcia@upsin.edu.mx", "Profesor123", Role.teacher, null,
                null, null, "Ciencias Básicas", true));
        users.put(3L, new User(3, "María López", "maria.lopez@upsin.edu.mx", "Profesor123", Role.teacher, null,
                null, null, "Tecnologías de la Información", true));
        users.put(4L, new User(4, "Carlos Hernández", "carlos.hernandez@upsin.edu.mx", "Profesor123", Role.teacher, null,
                null, null, "Ciencias Básicas", false));
        users.put(5L, new User(5, "Ana Torres", "ana.torres@upsin.edu.mx", "Profesor123", Role.teacher, null,
                null, null, "Idiomas", true));
        users.put(6L, new User(6, "Administrador Sistema", "admin@upsin.edu.mx", "Admin123", Role.admin, null,
                null, null, null, true));
        users.put(7L, new User(7, "Juan Pérez", "juan.perez@upsin.edu.mx", "Alumno123", Role.student, "2023500221",
                "Mecatrónica", 9, null, true));

        faculties.put(1L, new Faculty(1, "Facultad de Ingeniería"));
        faculties.put(2L, new Faculty(2, "Facultad de Ciencias"));

        subjects.put(1L, new Subject(1, "Inglés III", "ING-III", "Tecnologías de la Información e Innovación Digital", 3, 6,
                "Desarrollo de habilidades comunicativas en inglés, nivel intermedio."));
        subjects.put(2L, new Subject(2, "Desarrollo Del Pensamiento Y Toma De Decisiones", "DPTD", "Administración", 3, 6,
                "Herramientas para el análisis crítico y la toma de decisiones efectivas."));
        subjects.put(3L, new Subject(3, "Cálculo Integral", "CALC-INT", "Tecnologías de la Información e Innovación Digital", 6, 8,
                "Técnicas de integración y sus aplicaciones en ingeniería."));
        subjects.put(4L, new Subject(4, "Tópicos De Calidad Para El Diseño De Software", "TCDS", "Tecnologías de la Información e Innovación Digital", 3, 7,
                "Estándares y modelos de calidad aplicados al ciclo de vida del software."));
        subjects.put(5L, new Subject(5, "Bases De Datos", "BD", "Tecnologías de la Información e Innovación Digital", 5, 8,
                "Diseño, normalización e implementación de bases de datos relacionales."));
        subjects.put(6L, new Subject(6, "Programación Orientada A Objetos", "POO", "Tecnologías de la Información e Innovación Digital", 6, 9,
                "Principios de POO: herencia, polimorfismo, encapsulamiento y abstracción."));
        subjects.put(7L, new Subject(7, "Proyecto Integrador I", "PI-I", "Tecnologías de la Información e Innovación Digital", 3, 6,
                "Proyecto aplicado que integra los conocimientos del primer bloque de la carrera."));
        subjects.put(8L, new Subject(8, "Inglés VIII", "ING-VIII", "Administración", 8, 6,
                "Inglés avanzado orientado a negocios y comunicación profesional."));
        subjects.put(9L, new Subject(9, "Internet De Las Cosas", "IOT", "Tecnologías de la Información e Innovación Digital", 9, 8,
                "Diseño e implementación de soluciones conectadas mediante sensores y redes."));
        subjects.put(10L, new Subject(10, "Evaluación De Proyectos De Tecnología", "EPT", "Tecnologías de la Información e Innovación Digital", 7, 7,
                "Metodologías para evaluar la viabilidad técnica, económica y social de proyectos tecnológicos."));
        subjects.put(11L, new Subject(11, "Ciencia De Datos", "CD", "Tecnologías de la Información e Innovación Digital", 6, 9,
                "Análisis exploratorio, modelado estadístico y visualización de datos."));
        subjects.put(12L, new Subject(12, "Tecnologías Disruptivas", "TD", "Nanotecnología", 8, 6,
                "Panorama de tecnologías emergentes y su impacto en distintas industrias."));
        subjects.put(13L, new Subject(13, "Optativa III", "OPT-III", "Biotecnología", 9, 5,
                "Materia optativa de especialización según el área de interés del estudiante."));
        subjects.put(14L, new Subject(14, "Proyecto Integrador III", "PI-III", "Tecnologías de la Información e Innovación Digital", 9, 8,
                "Proyecto final que integra las competencias adquiridas a lo largo de la carrera."));

        groups.put(1L, new CourseGroup(1, 1, 5L, "3-1", 30));
        groups.put(2L, new CourseGroup(2, 2, 4L, "3-1", 28));
        groups.put(3L, new CourseGroup(3, 4, 2L, "3-1", 31));
        groups.put(4L, new CourseGroup(4, 4, 3L, "3-2", 27));
        groups.put(5L, new CourseGroup(5, 7, null, "3-1", 30));
        groups.put(6L, new CourseGroup(6, 9, 3L, "9-1", 22));
        groups.put(7L, new CourseGroup(7, 14, 2L, "9-1", 24));
        groups.put(8L, new CourseGroup(8, 13, 5L, "9-1", 18));

        enrollments.add(new Enrollment(1, 1, null, "Tecnologías de la Información e Innovación Digital"));
        enrollments.add(new Enrollment(1, 2, null, "Tecnologías de la Información e Innovación Digital"));
        enrollments.add(new Enrollment(1, 4, null, "Tecnologías de la Información e Innovación Digital"));
        enrollments.add(new Enrollment(1, 7, null, "Tecnologías de la Información e Innovación Digital"));
        enrollments.add(new Enrollment(7, 9, null, "Mecatrónica"));
        enrollments.add(new Enrollment(7, 14, null, "Mecatrónica"));
        enrollments.add(new Enrollment(7, 13, null, "Mecatrónica"));

        events.put(1L, new CalendarEvent(1, EventType.event, "Examen Cálculo Integral · Grupo 6-1", LocalDate.of(2026, 7, 8),
                LocalTime.of(10, 0), "Luis García", null, null, 2L, ""));
        events.put(2L, new CalendarEvent(2, EventType.notice, "Semana cultural", LocalDate.of(2026, 7, 10),
                null, "Administración", null, null, null, ""));
        events.put(3L, new CalendarEvent(3, EventType.event, "Examen Programación Orientada a Objetos · Grupo 9-1", LocalDate.of(2026, 7, 15),
                LocalTime.of(12, 0), "María López", null, null, 3L, ""));
        events.put(4L, new CalendarEvent(4, EventType.event, "Entrega Proyecto Integrador", LocalDate.of(2026, 7, 22),
                LocalTime.of(23, 59), "María López", null, null, 3L, ""));
        events.put(5L, new CalendarEvent(5, EventType.notice, "Mantenimiento de plataforma", LocalDate.of(2026, 7, 5),
                LocalTime.of(2, 0), "Sistema", null, null, null, ""));

        notes.put(1L, new UserNote(1, 1, "Repasar integrales antes del parcial", LocalDate.of(2026, 7, 7),
                LocalTime.of(9, 0), "Enfocarme en integración por partes y sustitución trigonométrica."));

        notifications.put(1L, new NotificationItem(1, "system", "Sistema DAINO", "Mantenimiento programado el 5 de julio",
                "La plataforma no estará disponible de 2:00 a 4:00 AM...", "09:14 AM", false, null));
        notifications.put(2L, new NotificationItem(2, "event", "Luis García", "Examen Cálculo Integral · Grupo 6-1",
                "Se ha agregado un nuevo evento a tu calendario: Examen...", "Ayer", false, LocalDate.of(2026, 7, 8)));
        notifications.put(3L, new NotificationItem(3, "note", "Recordatorio DAINO", "Tienes una nota pendiente para hoy",
                "Repasar integrales antes del parcial...", "Ayer", false, LocalDate.of(2026, 7, 7)));
        notifications.put(4L, new NotificationItem(4, "person", "María López", "Duda sobre la entrega del proyecto",
                "Hola Ana, quería confirmar si el formato PDF es aceptado...", "Lun", true, null));
        notifications.put(5L, new NotificationItem(5, "system", "Sistema DAINO", "Bienvenida a la nueva plataforma",
                "Gracias por unirte a la comunidad universitaria DAINO...", "20 jun", true, null));

        users.values().stream()
                .filter(user -> user.role() == Role.teacher)
                .forEach(user -> teacherExtras.put(user.id(), teacherProfileFor(user)));
    }

    private record EventParts(
            String title,
            LocalDate date,
            LocalTime time,
            Long groupId,
            Long subjectId,
            Long teacherId,
            String room) {
    }
}
