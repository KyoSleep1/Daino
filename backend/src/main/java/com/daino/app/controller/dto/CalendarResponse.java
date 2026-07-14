package com.daino.app.controller.dto;

import java.util.List;

import com.daino.app.model.OfficialSchedule;
import com.daino.app.model.UserNote;

public record CalendarResponse(List<UserNote> notes, List<OfficialSchedule> schedules) {
}
