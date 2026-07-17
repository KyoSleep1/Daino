package com.daino.app.domain.system;

public interface ApplicationSettingsRepository {
    ApplicationSettings load();
    ApplicationSettings save(ApplicationSettings settings);
}
