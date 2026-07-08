package com.daino.app.domain;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record UserNote(
        long id,
        long usuarioId,
        String titulo,
        LocalDate fecha,
        @JsonFormat(pattern = "HH:mm") LocalTime hora,
        String info) {
}
