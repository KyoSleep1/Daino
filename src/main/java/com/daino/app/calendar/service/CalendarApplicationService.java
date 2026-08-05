package com.daino.app.calendar.service;

import com.daino.app.calendar.domain.CalendarRepository;
import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.account.UserAccount;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CalendarApplicationService {

  private static final Locale SPANISH = Locale.forLanguageTag("es-MX");
  private static final DateTimeFormatter FULL_DATE =
      DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", SPANISH);
  private final CalendarRepository calendar;
  private final Clock clock;

  @Autowired
  public CalendarApplicationService(CalendarRepository calendar) {
    this(calendar, Clock.systemDefaultZone());
  }

  CalendarApplicationService(CalendarRepository calendar, Clock clock) {
    this.calendar = calendar;
    this.clock = clock;
  }

  public WeeklyView week(UserAccount user) {
    LocalDate today = LocalDate.now(clock);
    List<ScheduleEvent> events = calendar.schedulePatterns(user).stream()
        .filter(pattern -> pattern.day().getValue() <= DayOfWeek.FRIDAY.getValue())
        .filter(pattern -> activeOn(pattern, today))
        .map(this::event)
        .sorted(Comparator.comparing(ScheduleEvent::start)
            .thenComparing(ScheduleEvent::day)
            .thenComparing(ScheduleEvent::subject))
        .toList();

    List<DayColumn> days = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY).stream()
        .filter(day -> events.stream().anyMatch(event -> event.day() == day))
        .map(day -> new DayColumn(day,
            capitalize(day.getDisplayName(TextStyle.FULL, SPANISH)),
            capitalize(day.getDisplayName(TextStyle.SHORT, SPANISH))))
        .toList();

    Map<TimeSlotKey, List<ScheduleEvent>> grouped = new LinkedHashMap<>();
    events.stream().sorted(Comparator.comparing(ScheduleEvent::start)
        .thenComparing(ScheduleEvent::end)).forEach(event ->
        grouped.computeIfAbsent(new TimeSlotKey(event.start(), event.end()), key -> new ArrayList<>())
            .add(event));
    List<TimeSlot> slots = grouped.entrySet().stream()
        .map(entry -> new TimeSlot(entry.getKey().start(), entry.getKey().end(), entry.getValue()))
        .toList();
    return new WeeklyView("Horario de clases", days, slots, !events.isEmpty());
  }

  public List<CalendarRepository.NoteItem> notes(UserAccount user) {
    LocalDate today = LocalDate.now(clock);
    return calendar.notes(user.id(), today.minusYears(1), today.plusYears(1));
  }

  public DayView day(LocalDate date, UserAccount user) {
    List<CalendarRepository.NoteItem> notes = calendar.notes(user.id(), date, date);
    return day(date, YearMonth.from(date), notes, calendar.schedulePatterns(user));
  }

  public CalendarRepository.NoteItem note(long id, UserAccount user) {
    return calendar.note(id, user.id())
        .orElseThrow(() -> new DomainNotFoundException("La nota no existe."));
  }

  @Transactional
  public long createNote(String title, LocalDate date, LocalTime time, String info,
      UserAccount user) {
    return calendar.createNote(user.id(), draft(title, date, time, info));
  }

  @Transactional
  public void updateNote(long id, String title, LocalDate date, LocalTime time, String info,
      UserAccount user) {
    if (!calendar.updateNote(id, user.id(), draft(title, date, time, info))) {
      throw new DomainNotFoundException("La nota no existe.");
    }
  }

  @Transactional
  public void deleteNote(long id, UserAccount user) {
    if (!calendar.deleteNote(id, user.id())) {
      throw new DomainNotFoundException("La nota no existe.");
    }
  }

  private DayView day(LocalDate date, YearMonth selected,
      List<CalendarRepository.NoteItem> notes,
      List<CalendarRepository.SchedulePattern> patterns) {
    List<CalendarRepository.NoteItem> dayNotes = notes.stream()
        .filter(note -> note.date().equals(date)).toList();
    List<ScheduleEvent> events = patterns.stream()
        .filter(pattern -> pattern.day() == date.getDayOfWeek())
        .filter(pattern -> activeOn(pattern, date))
        .map(this::event)
        .toList();
    String weekday = capitalize(date.getDayOfWeek().getDisplayName(TextStyle.FULL, SPANISH));
    String fullDate = capitalize(date.format(FULL_DATE));
    return new DayView(date, date.getDayOfMonth(), weekday, fullDate,
        YearMonth.from(date).equals(selected), date.equals(LocalDate.now(clock)), dayNotes, events);
  }

  private CalendarRepository.NoteDraft draft(String title, LocalDate date, LocalTime time,
      String info) {
    String cleanTitle = title == null ? "" : title.strip();
    String cleanInfo = info == null ? "" : info.strip();
      if (cleanTitle.isBlank()) {
          throw new DomainValidationException("El título es obligatorio.");
      }
      if (cleanTitle.length() > 150) {
          throw new DomainValidationException("El título es demasiado largo.");
      }
      if (date == null) {
          throw new DomainValidationException("La fecha es obligatoria.");
      }
      if (time == null) {
          throw new DomainValidationException("La hora es obligatoria.");
      }
      if (cleanInfo.length() > 1000) {
          throw new DomainValidationException("La descripción es demasiado larga.");
      }
    return new CalendarRepository.NoteDraft(cleanTitle, date, time, cleanInfo);
  }

  private ScheduleEvent event(CalendarRepository.SchedulePattern pattern) {
    String toneKey = (pattern.subject() == null ? "" : pattern.subject())
        + "|" + (pattern.group() == null ? "" : pattern.group());
    return new ScheduleEvent(pattern.scheduleId(), pattern.day(), pattern.start(), pattern.end(),
        pattern.subject(), pattern.teacher(), pattern.room(), pattern.group(),
        Math.floorMod(toneKey.hashCode(), 5));
  }

  private boolean activeOn(CalendarRepository.SchedulePattern pattern, LocalDate date) {
    return (pattern.periodStart() == null || !date.isBefore(pattern.periodStart()))
        && (pattern.periodEnd() == null || !date.isAfter(pattern.periodEnd()));
  }

  private String capitalize(String value) {
    return Character.toUpperCase(value.charAt(0)) + value.substring(1);
  }

  public record WeeklyView(String title, List<DayColumn> days, List<TimeSlot> slots,
                           boolean hasClasses) {

  }

  public record DayColumn(DayOfWeek day, String label, String shortLabel) {

  }

  private record TimeSlotKey(LocalTime start, LocalTime end) {

  }

  public record TimeSlot(LocalTime start, LocalTime end, List<ScheduleEvent> events) {

    public List<ScheduleEvent> eventsFor(DayOfWeek day) {
      return events.stream().filter(event -> event.day() == day).toList();
    }
  }

  public record DayView(LocalDate date, int number, String weekdayLabel, String fullDateLabel,
                        boolean currentMonth, boolean today,
                        List<CalendarRepository.NoteItem> notes, List<ScheduleEvent> schedules) {

    public boolean hasActivity() {
      return !notes.isEmpty() || !schedules.isEmpty();
    }
  }

  public record ScheduleEvent(long scheduleId, DayOfWeek day, LocalTime start, LocalTime end,
                              String subject, String teacher, String room, String group, int tone) {

    public String groupLabel() {
      return group == null || group.isBlank() ? "" : "Grupo " + group;
    }

    public String roomLabel() {
      return room == null || room.isBlank() ? "Aula sin definir" : room;
    }

    public String teacherLabel() {
      return teacher == null || teacher.isBlank() ? "Docente sin asignar" : teacher;
    }

  }
}
