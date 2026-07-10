package com.daino.app.api.dto;

import java.util.List;

import com.daino.app.domain.OfficialSchedule;

public record ScheduleImportResponse(List<OfficialSchedule> schedules, List<String> warnings) {
}
