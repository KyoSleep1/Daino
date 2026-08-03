package com.daino.app.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class VerificationForm {

  @NotBlank(message = "Escribe tu correo institucional.")
  @Email(message = "Escribe un correo válido.")
  private String email = "";

  @NotBlank(message = "Escribe el código de verificación.")
  private String code = "";

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }
}
