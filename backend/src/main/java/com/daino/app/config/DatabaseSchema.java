package com.daino.app.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.ResultSet;

/** Adds columns introduced after the initial production dump without replacing existing data. */
@Component("databaseSchema")
public class DatabaseSchema {

    public DatabaseSchema(JdbcTemplate jdbc) {
        jdbc.execute("ALTER TABLE app_user ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE");
        jdbc.execute("ALTER TABLE subject ADD COLUMN IF NOT EXISTS subject_code VARCHAR(50) NULL");
        widenCareerColumn(jdbc, "student");
        widenCareerColumn(jdbc, "subject");
    }

    private void widenCareerColumn(JdbcTemplate jdbc, String table) {
        if (!needsWiderCareerColumn(jdbc, table)) {
            return;
        }
        try {
            jdbc.execute("ALTER TABLE " + table + " MODIFY COLUMN career VARCHAR(100) NOT NULL");
        } catch (DataAccessException ignored) {
            jdbc.execute("ALTER TABLE " + table + " ALTER COLUMN career VARCHAR(100)");
        }
    }

    private boolean needsWiderCareerColumn(JdbcTemplate jdbc, String table) {
        try (Connection connection = jdbc.getDataSource().getConnection();
                ResultSet columns = connection.getMetaData().getColumns(connection.getCatalog(), null, table, "career")) {
            return !columns.next() || columns.getInt("COLUMN_SIZE") < 100;
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo verificar la columna career de " + table + ".", exception);
        }
    }
}
