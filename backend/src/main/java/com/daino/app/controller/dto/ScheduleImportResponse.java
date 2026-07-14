package com.daino.app.controller.dto;

import java.util.List;

import com.daino.app.model.OfficialSchedule;

public record ScheduleImportResponse(List<OfficialSchedule> schedules, List<String> warnings) {
}
