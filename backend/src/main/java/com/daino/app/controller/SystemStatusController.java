package com.daino.app.controller;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.security.CurrentUser;

@RestController
@RequestMapping("/system")
public class SystemStatusController {

    private final JdbcTemplate jdbcTemplate;
    private final CurrentUser currentUser;

    public SystemStatusController(JdbcTemplate jdbcTemplate, CurrentUser currentUser) {
        this.jdbcTemplate = jdbcTemplate;
        this.currentUser = currentUser;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "service", "daino-backend",
                "status", "ok",
                "timestamp", OffsetDateTime.now().toString());
    }

    @GetMapping("/database")
    public ResponseEntity<Map<String, Object>> database() {
        currentUser.requireAdmin();
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of(
                    "status", "ok",
                    "query", "SELECT 1",
                    "result", result));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "status", "error",
                    "query", "SELECT 1",
                    "detail", "No se pudo conectar con MySQL. Revisa .env, Docker y el puerto configurado."));
        }
    }
}
