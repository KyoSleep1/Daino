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
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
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

  public MonthView month(Integer year, Integer month, UserAccount user) {
    YearMonth selected = selectedMonth(year, month);
    LocalDate first = selected.atDay(1);
    LocalDate last = selected.atEndOfMonth();
    List<CalendarRepository.NoteItem> notes = calendar.notes(user.id(), first, last);
    List<CalendarRepository.SchedulePattern> patterns = calendar.schedulePatterns(user);
    List<DayView> days = new ArrayList<>();
    for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
      days.add(day(date, selected, notes, patterns));
    }
    int leadingBlankDays = (first.getDayOfWeek().getValue() + 6) % 7;
    int trailingBlankDays = (7 - ((leadingBlankDays + days.size()) % 7)) % 7;
    YearMonth previous = selected.minusMonths(1);
    YearMonth next = selected.plusMonths(1);
    String title = capitalize(selected.getMonth().getDisplayName(TextStyle.FULL, SPANISH))
        + " " + selected.getYear();
    return new MonthView(selected.getYear(), selected.getMonthValue(), title,
        previous.getYear(), previous.getMonthValue(), next.getYear(), next.getMonthValue(),
        !days.stream().noneMatch(DayView::hasActivity), blankCells(leadingBlankDays),
        blankCells(trailingBlankDays), days);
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
        .filter(pattern -> !date.isBefore(pattern.periodStart())
            && !date.isAfter(pattern.periodEnd()))
        .map(pattern -> new ScheduleEvent(pattern.scheduleId(), pattern.start(), pattern.end(),
            pattern.subject(), pattern.teacher(), pattern.room(), pattern.group()))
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

  private YearMonth selectedMonth(Integer year, Integer month) {
    YearMonth now = YearMonth.now(clock);
      if (year == null && month == null) {
          return now;
      }
    try {
      return YearMonth.of(year == null ? now.getYear() : year,
          month == null ? now.getMonthValue() : month);
    } catch (RuntimeException exception) {
      throw new DomainValidationException("El mes seleccionado no es válido.");
    }
  }

  private String capitalize(String value) {
    return Character.toUpperCase(value.charAt(0)) + value.substring(1);
  }

  private List<Integer> blankCells(int count) {
    return IntStream.range(0, count).boxed().toList();
  }

  public record MonthView(int year, int month, String title, int previousYear,
                          int previousMonth, int nextYear, int nextMonth,
                          boolean hasActivities, List<Integer> leadingBlanks,
                          List<Integer> trailingBlanks, List<DayView> days) {

  }

  public record DayView(LocalDate date, int number, String weekdayLabel, String fullDateLabel,
                        boolean currentMonth, boolean today,
                        List<CalendarRepository.NoteItem> notes, List<ScheduleEvent> schedules) {

    public boolean hasActivity() {
      return !notes.isEmpty() || !schedules.isEmpty();
    }
  }

  public record ScheduleEvent(long scheduleId, LocalTime start, LocalTime end, String subject,
                              String teacher, String room, String group) {

  }
}
