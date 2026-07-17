package com.daino.app.academic.model;

public class Faculty {

  private final long id;
  private final String name;
  private final String acronym;
  private final boolean active;

  public Faculty(long id, String name, String acronym, boolean active) {
    this.id = id;
    this.name = name;
    this.acronym = acronym;
    this.active = active;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getAcronym() {
    return acronym;
  }

  public boolean isActive() {
    return active;
  }
}
