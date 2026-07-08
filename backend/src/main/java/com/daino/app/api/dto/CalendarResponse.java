package com.daino.app.api.dto;

import java.util.List;

import com.daino.app.domain.CalendarEvent;
import com.daino.app.domain.UserNote;

public record CalendarResponse(
        List<CalendarEvent> eventos,
        List<UserNote> notas) {
}
