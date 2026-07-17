package com.daino.app.application.system;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daino.app.domain.DomainAccessDeniedException;
import com.daino.app.domain.system.ApplicationSettings;
import com.daino.app.domain.system.ApplicationSettingsRepository;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRole;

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
            throw new DomainAccessDeniedException("Solo un administrador puede cambiar la configuración.");
        }
    }
}
