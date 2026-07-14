package com.daino.app.model;

import java.time.LocalDate;

public class AcademicPeriod {
    private long id;
    private int year;
    private String code;
    private String name;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean active;

    public AcademicPeriod() {
    }

    public AcademicPeriod(long id, int year, String code, String name, LocalDate startDate, LocalDate endDate,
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

    public void setId(long id) {
        this.id = id;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
