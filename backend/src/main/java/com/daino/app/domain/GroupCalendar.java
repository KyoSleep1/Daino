package com.daino.app.domain;

import java.time.LocalDateTime;
import java.util.List;

public record GroupCalendar(
        long id,
        long groupId,
        String sourceFilename,
        String sourceChecksum,
        String period,
        String program,
        String officialGroup,
        String tutor,
        int sourcePage,
        int sourcePageCount,
        LocalDateTime uploadedAt,
        long uploadedBy,
        List<ScheduleSlot> slots,
        List<String> warnings) {

    public GroupCalendar {
        sourceFilename = sourceFilename == null ? "" : sourceFilename.trim();
        sourceChecksum = sourceChecksum == null ? "" : sourceChecksum.trim();
        period = period == null ? "" : period.trim();
        program = program == null ? "" : program.trim();
        officialGroup = officialGroup == null ? "" : officialGroup.trim();
        tutor = tutor == null ? "" : tutor.trim();
        slots = slots == null ? List.of() : List.copyOf(slots);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
