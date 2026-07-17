package com.daino.app.domain.schedule;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.daino.app.domain.DomainValidationException;

public record ScheduleSlot(long id, DayOfWeek day, LocalTime startTime, LocalTime endTime,
        String subjectCode, String subjectName, String teacher, String room,
        Long courseOfferingId, Double matchConfidence, boolean needsReview) {

    public ScheduleSlot {
        if (id <= 0 || day == null || startTime == null || endTime == null
                || !endTime.isAfter(startTime)) {
            throw new DomainValidationException("El bloque del horario no es válido.");
        }
        subjectCode = clean(subjectCode);
        subjectName = required(subjectName, "La materia del bloque es obligatoria.");
        teacher = clean(teacher);
        room = clean(room);
    }

    public ScheduleSlot assignOffering(long offeringId, String newRoom) {
        if (offeringId <= 0) {
            throw new DomainValidationException("Selecciona una oferta académica válida.");
        }
        String assignedRoom = newRoom == null || newRoom.isBlank() ? room : newRoom.strip();
        return new ScheduleSlot(id, day, startTime, endTime, subjectCode, subjectName, teacher,
                assignedRoom, offeringId, 100.0, false);
    }

    private static String required(String value, String message) {
        String clean = clean(value);
        if (clean.isBlank()) throw new DomainValidationException(message);
        return clean;
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }
}
