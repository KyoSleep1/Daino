package com.daino.app.schedule.domain.repository;

import com.daino.app.schedule.domain.aggregate.OfficialSchedule;
import com.daino.app.schedule.domain.aggregate.ScheduleSlot;
import com.daino.app.schedule.domain.aggregate.ScheduleStatus;
import com.daino.app.schedule.domain.aggregate.ScheduleWarning;
import java.util.List;
import java.util.Optional;

public interface OfficialScheduleRepository {

  Optional<OfficialSchedule> findById(long id);

  void saveAssignment(long scheduleId, ScheduleSlot slot);

  void saveResolution(long scheduleId, ScheduleWarning warning);

  void publish(OfficialSchedule schedule);

  void archive(OfficialSchedule schedule);

  List<OfferingOption> offerings(long scheduleId);

  List<PeriodOption> periods();

  List<ScheduleSummary> recent();

  record OfferingOption(long id, String label) {

  }

  record PeriodOption(long id, String label) {

  }

  record ScheduleSummary(long id, String group, String period, ScheduleStatus status,
                         String sourceFilename) {

  }
}
