package com.daino.app.settings.service;

import com.daino.app.shared.domain.DomainAccessDeniedException;
import com.daino.app.settings.domain.ApplicationSettings;
import com.daino.app.settings.domain.ApplicationSettingsRepository;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.account.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationSettingsService {

  private final ApplicationSettingsRepository settings;

  public ApplicationSettingsService(ApplicationSettingsRepository settings) {
    this.settings = settings;
  }

  public ApplicationSettings current() {
    return settings.load();
  }

  public ApplicationSettings current(UserAccount actor) {
    requireAdministrator(actor);
    return current();
  }

  @Transactional
  public ApplicationSettings updateStudentRegistration(boolean enabled, UserAccount actor) {
    requireAdministrator(actor);
    return settings.save(current().withStudentSelfRegistration(enabled));
  }

  private void requireAdministrator(UserAccount actor) {
    if (actor.role() != UserRole.ADMIN) {
      throw new DomainAccessDeniedException(
          "Solo un administrador puede cambiar la configuración.");
    }
  }
}
