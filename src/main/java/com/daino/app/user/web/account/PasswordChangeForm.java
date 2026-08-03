package com.daino.app.user.web.account;

import jakarta.validation.constraints.NotBlank;

public class PasswordChangeForm {

  @NotBlank(message = "Escribe tu contraseña actual.")
  private String currentPassword = "";
  @NotBlank(message = "Escribe una contraseña nueva.")
  private String password = "";
  @NotBlank(message = "Confirma la contraseña nueva.")
  private String confirmation = "";

  public String getCurrentPassword() {
    return currentPassword;
  }

  public void setCurrentPassword(String v) {
    currentPassword = v;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String v) {
    password = v;
  }

  public String getConfirmation() {
    return confirmation;
  }

  public void setConfirmation(String v) {
    confirmation = v;
  }
}
