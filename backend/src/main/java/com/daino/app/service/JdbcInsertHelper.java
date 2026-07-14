package com.daino.app.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

final class JdbcInsertHelper {
    private JdbcInsertHelper() {
    }

    static long insert(JdbcTemplate jdbc, String sql, Object... values) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(sql, new String[] { "id" });
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
            return statement;
        }, keys);
        if (keys.getKey() == null) {
            throw new IllegalStateException("No se pudo obtener el identificador generado.");
        }
        return keys.getKey().longValue();
    }

    static String nullableText(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
