package com.daino.app.calendar.domain;

import com.daino.app.user.domain.account.UserAccount;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface CalendarRepository {

  List<NoteItem> notes(long userId, LocalDate from, LocalDate to);

  List<SchedulePattern> schedulePatterns(UserAccount user);

  Optional<NoteItem> note(long id, long userId);

  long createNote(long userId, NoteDraft note);

  boolean updateNote(long id, long userId, NoteDraft note);

  boolean deleteNote(long id, long userId);

  record NoteItem(long id, String title, LocalDate date, LocalTime time, String info) {

  }

  record NoteDraft(String title, LocalDate date, LocalTime time, String info) {

  }

  record SchedulePattern(long scheduleId, DayOfWeek day, LocalTime start, LocalTime end,
                         String subject, String teacher, String room, String group,
                         LocalDate periodStart,
                         LocalDate periodEnd) {

  }
}
