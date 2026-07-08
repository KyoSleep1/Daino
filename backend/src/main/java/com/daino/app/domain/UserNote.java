package com.daino.app.domain;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record UserNote(
        long id,
        long userId,
        String title,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime time,
        String info) {
}
