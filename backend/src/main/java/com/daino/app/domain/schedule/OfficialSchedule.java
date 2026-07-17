package com.daino.app.domain.schedule;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.DomainValidationException;

public final class OfficialSchedule {
    private final long id;
    private final long groupId;
    private final String group;
    private final long periodId;
    private final String period;
    private final String sourceFilename;
    private final List<ScheduleSlot> slots;
    private final List<ScheduleWarning> warnings;
    private ScheduleStatus status;
    private LocalDateTime publishedAt;

    public OfficialSchedule(long id, long groupId, String group, long periodId, String period,
            ScheduleStatus status, String sourceFilename, LocalDateTime publishedAt,
            List<ScheduleSlot> slots, List<ScheduleWarning> warnings) {
        this.id = id;
        this.groupId = groupId;
        this.group = group;
        this.periodId = periodId;
        this.period = period;
        this.status = status;
        this.sourceFilename = sourceFilename;
        this.publishedAt = publishedAt;
        this.slots = new ArrayList<>(slots == null ? List.of() : slots);
        this.warnings = new ArrayList<>(warnings == null ? List.of() : warnings);
    }

    public boolean hasPendingReview() {
        return slots.isEmpty() || slots.stream().anyMatch(slot -> slot.needsReview()
                || slot.courseOfferingId() == null)
                || warnings.stream().anyMatch(warning -> !warning.resolved());
    }

    public ScheduleWarning resolveWarning(long warningId, long actorId, LocalDateTime now) {
        requireDraft();
        for (int i = 0; i < warnings.size(); i++) {
            if (warnings.get(i).id() == warningId) {
                ScheduleWarning resolved = warnings.get(i).resolve(actorId, now);
                warnings.set(i, resolved);
                return resolved;
            }
        }
        throw new DomainNotFoundException("La advertencia no existe.");
    }

    public ScheduleSlot assignOffering(long slotId, long offeringId, String room) {
        requireDraft();
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).id() == slotId) {
                ScheduleSlot assigned = slots.get(i).assignOffering(offeringId, room);
                slots.set(i, assigned);
                return assigned;
            }
        }
        throw new DomainNotFoundException("El bloque del horario no existe.");
    }

    public void publish(LocalDateTime now) {
        requireDraft();
        if (hasPendingReview()) {
            throw new DomainValidationException(
                    "Resuelve todas las advertencias y bloques pendientes antes de publicar.");
        }
        status = ScheduleStatus.PUBLISHED;
        publishedAt = now;
    }

    public void archive() {
        if (status == ScheduleStatus.ARCHIVED) {
            throw new DomainValidationException("El horario ya está archivado.");
        }
        status = ScheduleStatus.ARCHIVED;
    }

    private void requireDraft() {
        if (status != ScheduleStatus.DRAFT) {
            throw new DomainValidationException("Solo se puede modificar un horario en borrador.");
        }
    }

    public long id() { return id; }
    public long groupId() { return groupId; }
    public String group() { return group; }
    public long periodId() { return periodId; }
    public String period() { return period; }
    public ScheduleStatus status() { return status; }
    public String sourceFilename() { return sourceFilename; }
    public LocalDateTime publishedAt() { return publishedAt; }
    public List<ScheduleSlot> slots() { return List.copyOf(slots); }
    public List<ScheduleWarning> warnings() { return List.copyOf(warnings); }
}
