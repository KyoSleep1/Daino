package com.daino.app.api.dto;

import java.util.List;

import com.daino.app.domain.OfficialSchedule;
import com.daino.app.domain.UserNote;

public record CalendarResponse(List<UserNote> notes, List<OfficialSchedule> schedules) {
}
