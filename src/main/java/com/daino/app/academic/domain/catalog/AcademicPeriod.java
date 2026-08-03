package com.daino.app.academic.domain.catalog;

import com.daino.app.shared.domain.DomainValidationException;
import java.time.LocalDate;

public final class AcademicPeriod {

  private final long id;
  private final int year;
  private final String code;
  private final String name;
  private final LocalDate startDate;
  private final LocalDate endDate;
  private final boolean active;

  private AcademicPeriod(long id, int year, String code, String name, LocalDate startDate,
      LocalDate endDate, boolean active) {
    if (id <= 0 || year < 2020 || year > 2100 || code == null || code.isBlank()
        || name == null || name.isBlank() || startDate == null || endDate == null
        || endDate.isBefore(startDate)) {
      throw new DomainValidationException("El periodo academico no es valido.");
    }
    this.id = id;
    this.year = year;
    this.code = code.strip();
    this.name = name.strip();
    this.startDate = startDate;
    this.endDate = endDate;
    this.active = active;
  }

  public static AcademicPeriod restore(long id, int year, String code, String name,
      LocalDate startDate, LocalDate endDate, boolean active) {
    return new AcademicPeriod(id, year, code, name, startDate, endDate, active);
  }

  public boolean contains(LocalDate date) {
    return date != null && !date.isBefore(startDate) && !date.isAfter(endDate);
  }

  public long id() {
    return id;
  }

  public int year() {
    return year;
  }

  public String code() {
    return code;
  }

  public String name() {
    return name;
  }

  public LocalDate startDate() {
    return startDate;
  }

  public LocalDate endDate() {
    return endDate;
  }

  public boolean active() {
    return active;
  }
}
