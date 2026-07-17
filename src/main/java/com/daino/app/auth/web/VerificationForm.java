package com.daino.app.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class VerificationForm {

  @NotBlank(message = "Escribe tu correo institucional.")
  @Email(message = "Escribe un correo válido.")
  private String email = "";

  @NotBlank(message = "Escribe el código de verificación.")
  @Pattern(regexp = "[0-9]{5}", message = "El código debe tener 5 dígitos.")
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
