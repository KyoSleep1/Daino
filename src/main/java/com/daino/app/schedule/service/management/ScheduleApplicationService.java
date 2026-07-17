package com.daino.app.schedule.service.management;

import com.daino.app.schedule.service.importing.ScheduleImportService;

import com.daino.app.shared.domain.DomainAccessDeniedException;
import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.schedule.domain.aggregate.OfficialSchedule;
import com.daino.app.schedule.domain.repository.OfficialScheduleRepository;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleApplicationService {

  private final OfficialScheduleRepository schedules;
  private final ScheduleImportService importer;
  private final Clock clock;

  @Autowired
  public ScheduleApplicationService(OfficialScheduleRepository schedules,
      ScheduleImportService importer) {
    this(schedules, importer, Clock.systemDefaultZone());
  }

  ScheduleApplicationService(OfficialScheduleRepository schedules, ScheduleImportService importer,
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
    var result = importer.upload(periodId, bytes, filename, actor.id());
    return new ImportResult(result.scheduleIds(), result.warnings());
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

  public record ImportResult(List<Long> scheduleIds, List<String> warnings) {

  }
}
