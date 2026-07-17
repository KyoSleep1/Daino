package com.daino.app.academic.web.catalog;

import com.daino.app.academic.domain.catalog.Faculty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class FacultyForm {

  @NotBlank(message = "Escribe el nombre de la facultad.")
  @Size(max = 120)
  private String name = "";
  @NotBlank(message = "Escribe las siglas.")
  @Size(max = 15)
  private String acronym = "";
  private boolean active = true;

  public static FacultyForm from(Faculty value) {
    FacultyForm f = new FacultyForm();
    f.name = value.name();
    f.acronym = value.acronym();
    f.active = value.active();
    return f;
  }

  public String getName() {
    return name;
  }

  public void setName(String v) {
    name = v;
  }

  public String getAcronym() {
    return acronym;
  }

  public void setAcronym(String v) {
    acronym = v;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean v) {
    active = v;
  }
}
