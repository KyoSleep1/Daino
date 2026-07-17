package com.daino.app.user.web.teacher;

import com.daino.app.user.domain.account.Teacher;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TeacherProfileForm {

  @NotBlank(message = "Escribe el nombre del profesor.")
  @Size(max = 75, message = "El nombre no puede exceder 75 caracteres.")
  private String name = "";

  @NotBlank(message = "Indica el área académica.")
  @Size(max = 80, message = "El área académica no puede exceder 80 caracteres.")
  private String academicArea = "";

  @Size(max = 500, message = "La biografía no puede exceder 500 caracteres.")
  private String biography = "";

  @Size(max = 80, message = "El contacto no puede exceder 80 caracteres.")
  private String contact = "";

  public static TeacherProfileForm from(Teacher teacher) {
    TeacherProfileForm form = new TeacherProfileForm();
    form.name = teacher.name().value();
    form.academicArea = teacher.academicArea();
    form.biography = teacher.biography();
    form.contact = teacher.contact();
    return form;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getAcademicArea() {
    return academicArea;
  }

  public void setAcademicArea(String academicArea) {
    this.academicArea = academicArea;
  }

  public String getBiography() {
    return biography;
  }

  public void setBiography(String biography) {
    this.biography = biography;
  }

  public String getContact() {
    return contact;
  }

  public void setContact(String contact) {
    this.contact = contact;
  }
}
