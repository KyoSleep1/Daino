package com.daino.app.academic.web.subject;

import com.daino.app.academic.domain.subject.Subject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SubjectForm {

  @NotBlank(message = "Escribe el nombre de la materia.")
  @Size(max = 120, message = "El nombre no puede exceder 120 caracteres.")
  private String name = "";

  @NotBlank(message = "Escribe el código de la materia.")
  @Size(max = 50, message = "El código no puede exceder 50 caracteres.")
  private String code = "";

  @Min(value = 0, message = "Los créditos no pueden ser negativos.")
  @Max(value = 100, message = "Los créditos no pueden exceder 100.")
  private int credits;

  @Size(max = 500, message = "La descripción no puede exceder 500 caracteres.")
  private String description = "";

  private boolean active = true;

  public static SubjectForm from(Subject subject) {
    SubjectForm form = new SubjectForm();
    form.name = subject.name();
    form.code = subject.code() == null ? "" : subject.code().value();
    form.credits = subject.credits();
    form.description = subject.description();
    form.active = subject.active();
    return form;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public int getCredits() {
    return credits;
  }

  public void setCredits(int credits) {
    this.credits = credits;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
