package com.daino.app.academic.model;

import java.time.LocalDate;

public class AcademicPeriod {

  private final long id;
  private final int year;
  private final String code;
  private final String name;
  private final LocalDate startDate;
  private final LocalDate endDate;
  private final boolean active;

  public AcademicPeriod(long id, int year, String code, String name, LocalDate startDate,
      LocalDate endDate,
      boolean active) {
    this.id = id;
    this.year = year;
    this.code = code;
    this.name = name;
    this.startDate = startDate;
    this.endDate = endDate;
    this.active = active;
  }

  public long getId() {
    return id;
  }

  public int getYear() {
    return year;
  }

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public LocalDate getStartDate() {
    return startDate;
  }

  public LocalDate getEndDate() {
    return endDate;
  }

  public boolean isActive() {
    return active;
  }
}
