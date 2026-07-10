package com.daino.app.domain;

import java.time.LocalDate;

public record AcademicPeriod(long id, int year, String code, String name, LocalDate startDate, LocalDate endDate,
        boolean active) {
}
