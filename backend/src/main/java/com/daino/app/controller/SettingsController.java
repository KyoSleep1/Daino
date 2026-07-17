package com.daino.app.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.security.CurrentUser;
import com.daino.app.service.SettingsService;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {
    private final SettingsService settingsService;
    private final CurrentUser currentUser;

    public SettingsController(SettingsService settingsService, CurrentUser currentUser) {
        this.settingsService = settingsService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public SettingsResponse settings() {
        currentUser.requireAdmin();
        return new SettingsResponse(settingsService.registrationEnabled());
    }

    @PatchMapping
    public SettingsResponse update(@RequestBody SettingsRequest request) {
        currentUser.requireAdmin();
        settingsService.updateRegistrationEnabled(request.registrationEnabled());
        return new SettingsResponse(settingsService.registrationEnabled());
    }

    public record SettingsRequest(boolean registrationEnabled) {}
    public record SettingsResponse(boolean registrationEnabled) {}
}
