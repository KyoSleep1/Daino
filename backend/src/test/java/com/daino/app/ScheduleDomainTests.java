package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.daino.app.domain.DomainValidationException;
import com.daino.app.domain.schedule.OfficialSchedule;
import com.daino.app.domain.schedule.ScheduleSlot;
import com.daino.app.domain.schedule.ScheduleStatus;
import com.daino.app.domain.schedule.ScheduleWarning;

class ScheduleDomainTests {
    @Test
    void incompleteScheduleCannotBePublished() {
        OfficialSchedule schedule = schedule();

        assertThat(schedule.hasPendingReview()).isTrue();
        assertThatThrownBy(() -> schedule.publish(LocalDateTime.parse("2026-07-16T12:00")))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("pendientes");
        assertThat(schedule.status()).isEqualTo(ScheduleStatus.DRAFT);
    }

    @Test
    void assignmentAndWarningResolutionUnlockPublicationAndArchive() {
        OfficialSchedule schedule = schedule();

        schedule.assignOffering(10, 50, "LAB-2");
        schedule.resolveWarning(20, 1, LocalDateTime.parse("2026-07-16T11:00"));
        schedule.publish(LocalDateTime.parse("2026-07-16T12:00"));

        assertThat(schedule.hasPendingReview()).isFalse();
        assertThat(schedule.status()).isEqualTo(ScheduleStatus.PUBLISHED);
        assertThat(schedule.slots().getFirst().room()).isEqualTo("LAB-2");
        assertThat(schedule.warnings().getFirst().resolvedBy()).isEqualTo(1);
        schedule.archive();
        assertThat(schedule.status()).isEqualTo(ScheduleStatus.ARCHIVED);
    }

    private OfficialSchedule schedule() {
        return new OfficialSchedule(1, 2, "3-1", 1, "May - August 2026",
                ScheduleStatus.DRAFT, "horario.pdf", null,
                List.of(new ScheduleSlot(10, DayOfWeek.MONDAY, LocalTime.of(8, 0),
                        LocalTime.of(9, 0), "BDD-1", "Bases De Datos", "Luis Garcia Lopez",
                        "", null, null, true)),
                List.of(new ScheduleWarning(20, "parser", "Revisar bloque", null, false,
                        null, null)));
    }
}
