package com.daino.app.domain;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record CalendarEvent(
        long id,
        EventType tipo,
        String titulo,
        LocalDate fecha,
        @JsonFormat(pattern = "HH:mm") LocalTime hora,
        String creador,
        Long grupoId,
        Long materiaId,
        Long profesorId,
        String salon) {
}
