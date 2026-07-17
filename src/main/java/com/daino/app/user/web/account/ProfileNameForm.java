package com.daino.app.user.web.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProfileNameForm {

  @NotBlank(message = "Escribe tu nombre completo.")
  @Size(max = 75)
  private String name = "";

  public String getName() {
    return name;
  }

  public void setName(String value) {
    name = value;
  }
}
