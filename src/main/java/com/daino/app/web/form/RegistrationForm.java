package com.daino.app.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class RegistrationForm {

  @NotBlank(message = "Escribe tu nombre completo.")
  private String name = "";

  @NotBlank(message = "Escribe tu correo institucional.")
  @Email(message = "Escribe un correo válido.")
  private String email = "";

  @NotNull(message = "Selecciona tu carrera.")
  private Long facultyId;

  @NotNull(message = "Selecciona tu grupo.")
  private Long groupId;

  @NotBlank(message = "Escribe una contraseña.")
  private String password = "";

  @NotBlank(message = "Confirma tu contraseña.")
  private String confirmPassword = "";

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public Long getFacultyId() {
    return facultyId;
  }

  public void setFacultyId(Long facultyId) {
    this.facultyId = facultyId;
  }

  public Long getGroupId() {
    return groupId;
  }

  public void setGroupId(Long groupId) {
    this.groupId = groupId;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getConfirmPassword() {
    return confirmPassword;
  }

  public void setConfirmPassword(String confirmPassword) {
    this.confirmPassword = confirmPassword;
  }
}
