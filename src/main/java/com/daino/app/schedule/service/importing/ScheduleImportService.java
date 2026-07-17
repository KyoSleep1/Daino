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
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

  public ScheduleImportService(AcademicCatalogRepository academicCatalog,
      FacultyRepository faculties, SubjectRepository subjects, ScheduleImportRepository imports,
      ScheduleBlockMatcher blockMatcher, OfficialCalendarPdfParser calendarParser) {
    this.academicCatalog = academicCatalog;
    this.faculties = faculties;
    this.subjects = subjects;
    this.imports = imports;
    this.blockMatcher = blockMatcher;
    this.calendarParser = calendarParser;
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
    int unmatchedSlots = 0;
    for (ParsedScheduleSlot slot : parsed.slots()) {
      ScheduleBlockMatcher.Match match = blockMatcher.closest(slot, offerings);
      imports.addSlot(scheduleId, new ImportedSlot(slot.day(), slot.startTime(), slot.endTime(),
          slot.subjectCode(), slot.subjectName(), slot.teacher(), slot.room(),
          match.offeringId(), match.confidence()));
      if (match.offeringId() == null) {
        unmatchedSlots++;
      }
    }
    if (unmatchedSlots > 0) {
      imports.addWarning(scheduleId, "unmatched_slots",
          unmatchedSlots + " bloques quedaron sin oferta académica relacionada.",
          "Revisar bloques marcados en el horario.");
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
    List<Subject> availableSubjects = subjects.findAll();
    List<TeacherCandidate> availableTeachers = imports.findTeachers();
    Set<Long> offeredSubjectIds = new HashSet<>(
        imports.findOfferedSubjectIds(facultyId, groupId, periodId));
    for (ParsedScheduleSlot slot : slots) {
      Subject subject = findSubject(slot, availableSubjects);
      TeacherCandidate teacher = findTeacher(slot, availableTeachers);
      if (subject == null || teacher == null) {
        continue;
      }
      addDetectedCode(subject, slot.subjectCode());
      if (offeredSubjectIds.add(subject.id())) {
        imports.createOffering(facultyId, groupId, periodId, subject.id(), teacher.id());
      }
    }
  }

  private Subject findSubject(ParsedScheduleSlot slot, List<Subject> available) {
    return available.stream()
        .filter(item -> item.code() != null && !normalize(slot.subjectCode()).isBlank()
            && normalize(slot.subjectCode()).equals(normalize(item.code().value())))
        .findFirst()
        .orElseGet(() -> available.stream()
            .filter(item -> !normalize(slot.subjectName()).isBlank()
                && (normalize(item.name()).contains(normalize(slot.subjectName()))
                || normalize(slot.subjectName()).contains(normalize(item.name()))))
            .findFirst().orElse(null));
  }

  private TeacherCandidate findTeacher(ParsedScheduleSlot slot, List<TeacherCandidate> available) {
    return available.stream()
        .filter(item -> !normalize(slot.teacher()).isBlank()
            && normalize(slot.teacher()).contains(normalize(item.name())))
        .findFirst().orElse(null);
  }

  private void addDetectedCode(Subject subject, String detectedCode) {
    if (subject.code() != null || detectedCode == null
        || !detectedCode.strip().matches("[A-Za-z0-9._-]+")) {
      return;
    }
    subjects.save(subject.update(subject.name(), SubjectCode.of(detectedCode), subject.credits(),
        subject.description()));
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
