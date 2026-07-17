package com.daino.app.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ResetPasswordForm {

  @NotBlank(message = "Escribe tu correo institucional.")
  @Email(message = "Escribe un correo válido.")
  private String email = "";

  @NotBlank(message = "Escribe el código de verificación.")
  @Pattern(regexp = "[0-9]{5}", message = "El código debe tener 5 dígitos.")
  private String code = "";

  @NotBlank(message = "Escribe una contraseña nueva.")
  private String password = "";

  @NotBlank(message = "Confirma tu contraseña nueva.")
  private String confirmPassword = "";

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
