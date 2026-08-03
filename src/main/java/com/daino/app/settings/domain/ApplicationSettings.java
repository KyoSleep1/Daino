package com.daino.app.settings.domain;

public record ApplicationSettings(boolean studentSelfRegistrationEnabled) {

  public ApplicationSettings withStudentSelfRegistration(boolean enabled) {
    return new ApplicationSettings(enabled);
  }
}
