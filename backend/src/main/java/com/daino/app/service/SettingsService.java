package com.daino.app.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {
    private final JdbcTemplate jdbc;

    public SettingsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean registrationEnabled() {
        return jdbc.query(
                "SELECT setting_value FROM app_setting WHERE setting_key = 'student_self_registration_enabled'",
                (rs, row) -> Boolean.parseBoolean(rs.getString(1)))
                .stream()
                .findFirst()
                .orElse(true);
    }

    @Transactional
    public void updateRegistrationEnabled(boolean enabled) {
        int updated = jdbc.update(
                "UPDATE app_setting SET setting_value=?, updated_at=CURRENT_TIMESTAMP WHERE setting_key='student_self_registration_enabled'",
                Boolean.toString(enabled));
        if (updated == 0) {
            jdbc.update(
                    "INSERT INTO app_setting (setting_key, setting_value) VALUES ('student_self_registration_enabled', ?)",
                    Boolean.toString(enabled));
        }
    }
}
