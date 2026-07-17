package com.daino.app.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class RecoveryRequestForm {

  @NotBlank(message = "Escribe tu correo institucional.")
  @Email(message = "Escribe un correo válido.")
  private String email = "";

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }
}
