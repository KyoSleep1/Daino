package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;

import com.daino.app.application.calendar.CalendarRepository;
import com.daino.app.application.subject.SubjectQueryRepository;
import com.daino.app.domain.schedule.OfficialScheduleRepository;
import com.daino.app.domain.schedule.ScheduleStatus;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.UserRepository;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JdbcRepositoryTests {
    @Autowired CalendarRepository calendar;
    @Autowired OfficialScheduleRepository schedules;
    @Autowired SubjectQueryRepository subjects;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;

    @Test
    void calendarRepositoryScopesNotesByOwner() {
        long id = calendar.createNote(3, new CalendarRepository.NoteDraft("Nota JDBC",
                LocalDate.of(2026, 7, 20), LocalTime.of(12, 30), "Privada"));

        assertThat(calendar.note(id, 3)).isPresent();
        assertThat(calendar.note(id, 2)).isEmpty();
        assertThat(calendar.notes(2, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31)))
                .extracting(CalendarRepository.NoteItem::title).doesNotContain("Nota JDBC");
    }

    @Test
    void scheduleRepositoryRestoresTypedAggregateState() {
        jdbc.update("""
                INSERT INTO official_schedule
                    (id,student_group_id,academic_period_id,status,source_filename,source_checksum,uploaded_by)
                VALUES (150,2,1,'draft','jdbc.pdf','checksum',1)
                """);

        var schedule = schedules.findById(150).orElseThrow();

        assertThat(schedule.status()).isEqualTo(ScheduleStatus.DRAFT);
        assertThat(schedule.group()).isEqualTo("3-1");
        assertThat(schedule.slots()).isEmpty();
        assertThat(schedule.hasPendingReview()).isTrue();
    }

    @Test
    void subjectQueryPaginatesAgainstTheRealJdbcAdapter() {
        var actor = users.findByEmail(InstitutionalEmail.of("admin@upsin.edu.mx")).orElseThrow();
        var page = subjects.findPage(new SubjectQueryRepository.SubjectFilter("Bases", null,
                false, 1, 12), actor);

        assertThat(page.items()).extracting(SubjectQueryRepository.SubjectListItem::name)
                .containsExactly("Bases De Datos");
        assertThat(page.totalItems()).isEqualTo(1);
    }
}
