package com.daino.app.settings.domain;

public interface ApplicationSettingsRepository {

  ApplicationSettings load();

  ApplicationSettings save(ApplicationSettings settings);
}
