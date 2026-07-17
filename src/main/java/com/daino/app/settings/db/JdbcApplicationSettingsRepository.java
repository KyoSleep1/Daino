package com.daino.app.settings.db;

import com.daino.app.settings.domain.ApplicationSettings;
import com.daino.app.settings.domain.ApplicationSettingsRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcApplicationSettingsRepository implements ApplicationSettingsRepository {

  private static final String REGISTRATION_KEY = "student_self_registration_enabled";
  private final JdbcTemplate jdbc;

  public JdbcApplicationSettingsRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public ApplicationSettings load() {
    boolean enabled = jdbc.query("""
            SELECT setting_value FROM app_setting WHERE setting_key = ?
            """, (rs, row) -> Boolean.parseBoolean(rs.getString(1)), REGISTRATION_KEY)
        .stream().findFirst().orElse(true);
    return new ApplicationSettings(enabled);
  }

  @Override
  public ApplicationSettings save(ApplicationSettings settings) {
    int updated = jdbc.update("""
        UPDATE app_setting SET setting_value = ?, updated_at = CURRENT_TIMESTAMP
         WHERE setting_key = ?
        """, Boolean.toString(settings.studentSelfRegistrationEnabled()), REGISTRATION_KEY);
    if (updated == 0) {
      jdbc.update("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)",
          REGISTRATION_KEY, Boolean.toString(settings.studentSelfRegistrationEnabled()));
    }
    return settings;
  }
}
