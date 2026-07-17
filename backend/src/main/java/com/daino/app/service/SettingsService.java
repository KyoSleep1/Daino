package com.daino.app.service;

import com.daino.app.domain.system.ApplicationSettingsRepository;
import org.springframework.stereotype.Service;

@Service
public class SettingsService {

  private final ApplicationSettingsRepository settings;

  public SettingsService(ApplicationSettingsRepository settings) {
    this.settings = settings;
  }

  public boolean registrationEnabled() {
    return settings.load().studentSelfRegistrationEnabled();
  }

  public void updateRegistrationEnabled(boolean enabled) {
    settings.save(settings.load().withStudentSelfRegistration(enabled));
  }
}
