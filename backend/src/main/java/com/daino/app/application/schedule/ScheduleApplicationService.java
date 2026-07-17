package com.daino.app.application.schedule;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import com.daino.app.domain.DomainAccessDeniedException;
import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.schedule.OfficialSchedule;
import com.daino.app.domain.schedule.OfficialScheduleRepository;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRole;
import com.daino.app.service.ScheduleService;

@Service
public class ScheduleApplicationService {
    private final OfficialScheduleRepository schedules;
    private final ScheduleService importer;
    private final Clock clock;

    @Autowired
    public ScheduleApplicationService(OfficialScheduleRepository schedules, ScheduleService importer) {
        this(schedules, importer, Clock.systemDefaultZone());
    }

    ScheduleApplicationService(OfficialScheduleRepository schedules, ScheduleService importer,
            Clock clock) {
        this.schedules = schedules;
        this.importer = importer;
        this.clock = clock;
    }

    public OfficialSchedule review(long id, UserAccount actor) {
        requireAdmin(actor);
        return require(id);
    }

    public List<OfficialScheduleRepository.OfferingOption> offerings(long id, UserAccount actor) {
        requireAdmin(actor);
        require(id);
        return schedules.offerings(id);
    }

    public List<OfficialScheduleRepository.PeriodOption> periods(UserAccount actor) {
        requireAdmin(actor);
        return schedules.periods();
    }

    public List<OfficialScheduleRepository.ScheduleSummary> recent(UserAccount actor) {
        requireAdmin(actor);
        return schedules.recent();
    }

    @Transactional
    public ImportResult upload(Long periodId, byte[] bytes, String filename, UserAccount actor) {
        requireAdmin(actor);
        var result = importer.uploadSchedules(periodId, bytes, filename, actor.id());
        return new ImportResult(result.schedules().stream().map(item -> item.getId()).toList(),
                result.warnings());
    }

    @Transactional
    public void assign(long scheduleId, long slotId, long offeringId, String room,
            UserAccount actor) {
        requireAdmin(actor);
        OfficialSchedule schedule = require(scheduleId);
        var slot = schedule.assignOffering(slotId, offeringId, room);
        schedules.saveAssignment(scheduleId, slot);
    }

    @Transactional
    public void resolve(long scheduleId, long warningId, UserAccount actor) {
        requireAdmin(actor);
        OfficialSchedule schedule = require(scheduleId);
        var warning = schedule.resolveWarning(warningId, actor.id(), LocalDateTime.now(clock));
        schedules.saveResolution(scheduleId, warning);
    }

    @Transactional
    public void publish(long scheduleId, UserAccount actor) {
        requireAdmin(actor);
        OfficialSchedule schedule = require(scheduleId);
        schedule.publish(LocalDateTime.now(clock));
        schedules.publish(schedule);
    }

    @Transactional
    public void archive(long scheduleId, UserAccount actor) {
        requireAdmin(actor);
        OfficialSchedule schedule = require(scheduleId);
        schedule.archive();
        schedules.archive(schedule);
    }

    private OfficialSchedule require(long id) {
        return schedules.findById(id)
                .orElseThrow(() -> new DomainNotFoundException("El horario no existe."));
    }

    private void requireAdmin(UserAccount actor) {
        if (actor.role() != UserRole.ADMIN) {
            throw new DomainAccessDeniedException("Solo un administrador puede gestionar horarios.");
        }
    }

    public record ImportResult(List<Long> scheduleIds, List<String> warnings) {}
}
