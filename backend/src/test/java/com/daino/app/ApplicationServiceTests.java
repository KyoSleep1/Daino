package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.daino.app.application.calendar.CalendarApplicationService;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.UserRepository;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApplicationServiceTests {
    @Autowired CalendarApplicationService calendar;
    @Autowired UserRepository users;

    @Test
    void calendarUseCaseCreatesUpdatesAndDeletesAnOwnerScopedNote() {
        var student = users.findByEmail(InstitutionalEmail.of("2023500378@upsin.edu.mx"))
                .orElseThrow();
        LocalDate date = LocalDate.of(2026, 7, 21);

        long id = calendar.createNote("Revisar proyecto", date, LocalTime.of(9, 0),
                "Primera versión", student);
        assertThat(calendar.day(date, student).notes()).extracting(note -> note.title())
                .containsExactly("Revisar proyecto");

        calendar.updateNote(id, "Entregar proyecto", date, LocalTime.of(10, 0),
                "Versión final", student);
        assertThat(calendar.note(id, student).title()).isEqualTo("Entregar proyecto");

        calendar.deleteNote(id, student);
        assertThat(calendar.day(date, student).notes()).isEmpty();
    }
}
