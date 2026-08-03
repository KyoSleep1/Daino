package com.daino.app.schedule.service.importing;

import com.daino.app.academic.domain.repository.AcademicCatalogRepository;
import com.daino.app.academic.domain.catalog.AcademicPeriod;
import com.daino.app.academic.domain.catalog.Faculty;
import com.daino.app.academic.domain.repository.FacultyRepository;
import com.daino.app.academic.domain.catalog.StudentGroup;
import com.daino.app.academic.domain.subject.Subject;
import com.daino.app.academic.domain.subject.SubjectCode;
import com.daino.app.academic.domain.repository.SubjectRepository;
import com.daino.app.schedule.domain.repository.ScheduleImportRepository;
import com.daino.app.schedule.domain.repository.ScheduleImportRepository.DraftSource;
import com.daino.app.schedule.domain.repository.ScheduleImportRepository.ImportedSlot;
import com.daino.app.schedule.domain.repository.ScheduleImportRepository.OfferingCandidate;
import com.daino.app.schedule.domain.repository.ScheduleImportRepository.TeacherCandidate;
import com.daino.app.schedule.service.importing.OfficialCalendarPdfParser.ParsedCalendar;
import com.daino.app.schedule.service.importing.OfficialCalendarPdfParser.ParsedScheduleSlot;
import com.daino.app.shared.domain.DomainValidationException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleImportService {

  private final AcademicCatalogRepository academicCatalog;
  private final FacultyRepository faculties;
  private final SubjectRepository subjects;
  private final ScheduleImportRepository imports;
  private final ScheduleBlockMatcher blockMatcher;
  private final OfficialCalendarPdfParser calendarParser;
  private final PasswordEncoder passwords;

  public ScheduleImportService(AcademicCatalogRepository academicCatalog,
      FacultyRepository faculties, SubjectRepository subjects, ScheduleImportRepository imports,
      ScheduleBlockMatcher blockMatcher, OfficialCalendarPdfParser calendarParser,
      PasswordEncoder passwords) {
    this.academicCatalog = academicCatalog;
    this.faculties = faculties;
    this.subjects = subjects;
    this.imports = imports;
    this.blockMatcher = blockMatcher;
    this.calendarParser = calendarParser;
    this.passwords = passwords;
  }

  @Transactional
  public ScheduleImportResult upload(Long requestedPeriodId, byte[] pdfBytes, String filename,
      long actorId) {
    validatePdfUpload(pdfBytes, filename);
    List<ParsedCalendar> parsedCalendars = calendarParser.parseAll(pdfBytes);
    long periodId = resolvePeriod(requestedPeriodId, parsedCalendars);
    List<Long> scheduleIds = new ArrayList<>();
    List<String> warnings = new ArrayList<>();
    for (ParsedCalendar parsed : parsedCalendars) {
      DetectedGroup detected = detectGroup(parsed.officialGroup(), parsed.program());
      if (detected == null) {
        warnings.add("Página " + parsed.sourcePage() + ": no se pudo relacionar el grupo '"
            + parsed.officialGroup() + "'.");
        continue;
      }
      scheduleIds.add(createDraft(detected.facultyId(), detected.groupId(), periodId, pdfBytes,
          filename, actorId, parsed));
    }
    if (scheduleIds.isEmpty() && warnings.isEmpty()) {
      warnings.add("No se detectaron horarios relacionables dentro del PDF.");
    }
    return new ScheduleImportResult(scheduleIds, warnings);
  }

  private long createDraft(long facultyId, long groupId, long periodId, byte[] pdfBytes,
      String filename, long actorId, ParsedCalendar parsed) {
    StudentGroup group = requireGroup(groupId);
    if (!group.belongsTo(facultyId)) {
      throw new DomainValidationException(
          "El grupo detectado no pertenece a la facultad detectada.");
    }
    requirePeriod(periodId);
    long scheduleId = imports.replaceDraft(new DraftSource(groupId, periodId,
        cleanFilename(filename), checksum(pdfBytes), parsed.sourcePage(),
        parsed.sourcePageCount(), actorId));
    ensureOfferings(parsed.slots(), facultyId, groupId, periodId);
    List<OfferingCandidate> offerings = imports.findOfferings(facultyId, groupId, periodId);
    for (ParsedScheduleSlot slot : parsed.slots()) {
      ScheduleBlockMatcher.Match match = blockMatcher.closest(slot, offerings);
      imports.addSlot(scheduleId, new ImportedSlot(slot.day(), slot.startTime(), slot.endTime(),
          slot.subjectCode(), slot.subjectName(), slot.teacher(), slot.room(),
          match.offeringId(), match.confidence()));
    }
    for (String warning : parsed.warnings()) {
      imports.addWarning(scheduleId, "parser", warning, null);
    }
    return scheduleId;
  }

  private long resolvePeriod(Long requestedPeriodId, List<ParsedCalendar> calendars) {
    if (requestedPeriodId != null && requestedPeriodId > 0) {
      return requirePeriod(requestedPeriodId).id();
    }
    List<AcademicPeriod> periods = academicCatalog.findPeriods();
    for (ParsedCalendar calendar : calendars) {
      AcademicPeriod detected = matchAcademicPeriod(calendar.period(), periods);
      if (detected != null) {
        return detected.id();
      }
    }
    LocalDate today = LocalDate.now();
    return periods.stream().filter(period -> period.contains(today)).findFirst()
        .orElseGet(() -> periods.stream()
            .filter(period -> !period.startDate().isBefore(today))
            .min(Comparator.comparing(AcademicPeriod::startDate))
            .orElseGet(() -> periods.stream()
                .max(Comparator.comparing(AcademicPeriod::endDate))
                .orElseThrow(() -> new DomainValidationException(
                    "No hay periodos académicos configurados."))))
        .id();
  }

  private AcademicPeriod matchAcademicPeriod(String rawPeriod, List<AcademicPeriod> periods) {
    String normalized = normalize(rawPeriod);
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
    Integer detectedYear = year;
    String detectedCode = code;
    return periods.stream()
        .filter(period -> detectedYear == null || period.year() == detectedYear)
        .filter(period -> period.code().equalsIgnoreCase(detectedCode))
        .findFirst()
        .orElseGet(() -> periods.stream()
            .filter(period -> period.code().equalsIgnoreCase(detectedCode))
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
    Faculty faculty = findFaculty(acronym, program);
    if (faculty == null) {
      return null;
    }
    StudentGroup group = academicCatalog.findGroupsByFacultyId(faculty.id()).stream()
        .filter(item -> item.hasCoordinates(term, section))
        .findFirst().orElse(null);
    return group == null ? null : new DetectedGroup(faculty.id(), group.id());
  }

  private Faculty findFaculty(String acronym, String program) {
    List<Faculty> available = faculties.findAll();
    Faculty faculty = available.stream()
        .filter(item -> item.acronym().equalsIgnoreCase(acronym))
        .findFirst().orElse(null);
    if (faculty == null && acronym.equals("TI")) {
      faculty = available.stream()
          .filter(item -> item.acronym().equalsIgnoreCase("TIID"))
          .findFirst().orElse(null);
    }
    if (faculty == null && program != null && !program.isBlank()) {
      String normalizedProgram = normalize(program);
      faculty = available.stream().filter(item -> {
        String normalizedName = normalize(item.name());
        return normalizedName.contains(normalizedProgram)
            || normalizedProgram.contains(normalizedName);
      }).findFirst().orElse(null);
    }
    return faculty;
  }

  private void ensureOfferings(List<ParsedScheduleSlot> slots, long facultyId, long groupId,
      long periodId) {
    List<Subject> availableSubjects = new ArrayList<>(subjects.findAll());
    List<TeacherCandidate> availableTeachers = new ArrayList<>(imports.findTeachers());
    Map<String, Subject> synchronizedSubjects = new LinkedHashMap<>();
    Map<String, TeacherCandidate> synchronizedTeachers = new LinkedHashMap<>();
    Set<Long> offeredSubjectIds = new HashSet<>();
    imports.deactivateOfferings(facultyId, groupId, periodId);
    for (ParsedScheduleSlot slot : slots) {
      String subjectKey = subjectKey(slot);
      Subject subject = synchronizedSubjects.get(subjectKey);
      if (subject == null) {
        subject = synchronizeSubject(slot, availableSubjects);
        if (subject != null) {
          synchronizedSubjects.put(subjectKey, subject);
        }
      }
      String teacherName = canonicalTeacherName(slot.teacher());
      String teacherKey = normalize(teacherName);
      TeacherCandidate teacher = synchronizedTeachers.get(teacherKey);
      if (teacher == null && !teacherKey.isBlank()) {
        teacher = synchronizeTeacher(teacherName, availableTeachers);
        synchronizedTeachers.put(teacherKey, teacher);
      }
      if (subject == null || teacher == null) {
        continue;
      }
      if (offeredSubjectIds.add(subject.id())) {
        imports.createOffering(facultyId, groupId, periodId, subject.id(), teacher.id());
      }
    }
  }

  private Subject synchronizeSubject(ParsedScheduleSlot slot, List<Subject> available) {
    String officialName = catalogSubjectName(slot.subjectName());
    String code = catalogCode(slot.subjectCode());
    if (officialName.isBlank() && code.isBlank()) {
      return null;
    }
    Subject byName = available.stream()
        .filter(item -> !officialName.isBlank()
            && normalize(item.name()).equals(normalize(officialName)))
        .findFirst().orElse(null);
    Subject byCode = available.stream()
        .filter(item -> item.code() != null && !code.isBlank()
            && normalize(item.code().value()).equals(normalize(code)))
        .findFirst().orElse(null);
    SubjectCode officialCode = code.isBlank() ? null : SubjectCode.of(code);
    if (byName != null) {
      if (byCode != null && byCode.id() != byName.id()) {
        Subject cleared = subjects.save(byCode.update(byCode.name(), null, byCode.credits(),
            byCode.description()));
        replaceSubject(available, cleared);
      }
      if (officialCode != null && (byName.code() == null
          || !byName.code().value().equalsIgnoreCase(officialCode.value()))) {
        byName = subjects.save(byName.update(byName.name(), officialCode, byName.credits(),
            byName.description()));
        replaceSubject(available, byName);
      }
      return byName;
    }
    if (byCode != null) {
      if (!officialName.isBlank() && !normalize(byCode.name()).equals(normalize(officialName))) {
        byCode = subjects.save(byCode.update(officialName, officialCode, byCode.credits(),
            byCode.description()));
        replaceSubject(available, byCode);
      }
      return byCode;
    }
    Subject created = subjects.save(Subject.create(officialName.isBlank() ? code : officialName,
        officialCode, 0, "Importada del horario oficial."));
    available.add(created);
    return created;
  }

  private TeacherCandidate synchronizeTeacher(String teacherName,
      List<TeacherCandidate> available) {
    TeacherCandidate existing = available.stream()
        .filter(item -> normalize(canonicalTeacherName(item.name())).equals(normalize(teacherName)))
        .findFirst().orElse(null);
    if (existing != null) {
      return existing;
    }
    String email = "horario." + checksum(normalize(teacherName)
        .getBytes(StandardCharsets.UTF_8)).substring(0, 16) + "@upsin.edu.mx";
    TeacherCandidate created = imports.createInactiveTeacher(teacherName, email,
        passwords.encode(UUID.randomUUID().toString()));
    available.add(created);
    return created;
  }

  private void replaceSubject(List<Subject> available, Subject replacement) {
    for (int index = 0; index < available.size(); index++) {
      if (available.get(index).id() == replacement.id()) {
        available.set(index, replacement);
        return;
      }
    }
    available.add(replacement);
  }

  private String subjectKey(ParsedScheduleSlot slot) {
    String code = catalogCode(slot.subjectCode());
    return code.isBlank() ? normalize(slot.subjectName()) : code;
  }

  private String catalogCode(String value) {
    return ScheduleTextNormalizer.withoutAccents(value).toUpperCase(Locale.ROOT)
        .replaceAll("[^A-Z0-9._-]", "");
  }

  private String catalogSubjectName(String value) {
    String clean = value == null ? "" : value.strip().replaceAll("\\s+", " ");
    if (clean.isBlank()) {
      return "";
    }
    String[] words = clean.toLowerCase(Locale.forLanguageTag("es-MX")).split(" ");
    Set<String> connectors = Set.of("de", "del", "el", "la", "las", "los", "para", "y",
        "en");
    for (int index = 0; index < words.length; index++) {
      String word = words[index];
      if (word.matches("[ivxlcdm]+")) {
        words[index] = word.toUpperCase(Locale.ROOT);
      } else if (index == 0 || !connectors.contains(word)) {
        words[index] = Character.toUpperCase(word.charAt(0)) + word.substring(1);
      }
    }
    return String.join(" ", words);
  }

  private String canonicalTeacherName(String value) {
    String clean = value == null ? "" : value.strip().replaceAll("\\s+", " ");
    return clean.replaceFirst(
        "(?i)^(ing|mc|m\\.c|lcda|lcdo|lic|dr|dra|mtro|mtra)\\.\\s+", "").strip();
  }

  private StudentGroup requireGroup(long id) {
    return academicCatalog.findGroupById(id)
        .orElseThrow(() -> new DomainValidationException("El grupo no existe."));
  }

  private AcademicPeriod requirePeriod(long id) {
    return academicCatalog.findPeriodById(id)
        .orElseThrow(() -> new DomainValidationException("El periodo académico no existe."));
  }

  private void validatePdfUpload(byte[] bytes, String filename) {
    if (bytes == null || bytes.length == 0) {
      throw new DomainValidationException("Selecciona un PDF de horario.");
    }
    if (bytes.length > 15 * 1024 * 1024) {
      throw new DomainValidationException("El PDF no puede superar 15 MB.");
    }
    if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
      throw new DomainValidationException("El archivo debe ser PDF.");
    }
    if (bytes.length < 5 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D'
        || bytes[3] != 'F' || bytes[4] != '-') {
      throw new DomainValidationException(
          "El contenido del archivo no corresponde a un PDF válido.");
    }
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
    return ScheduleTextNormalizer.alphanumeric(value);
  }

  private record DetectedGroup(long facultyId, long groupId) {

  }

  public record ScheduleImportResult(List<Long> scheduleIds, List<String> warnings) {

  }
}
