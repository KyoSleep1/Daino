package com.daino.app.domain;

import java.time.LocalDateTime;
import java.util.List;

public record OfficialSchedule(
        long id,
        long groupId,
        String group,
        long periodId,
        String period,
        String status,
        String sourceFilename,
        int sourcePage,
        int sourcePageCount,
        LocalDateTime uploadedAt,
        Long uploadedBy,
        LocalDateTime publishedAt,
        List<ScheduleSlot> slots,
        List<ScheduleWarning> warnings) {
    public OfficialSchedule {
        slots = slots == null ? List.of() : List.copyOf(slots);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
