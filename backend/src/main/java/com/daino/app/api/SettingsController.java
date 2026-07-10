package com.daino.app.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.daino.app.security.CurrentUser;
import com.daino.app.service.DainoDatabaseService;

@RestController
@RequestMapping("/settings")
public class SettingsController {
    private final DainoDatabaseService store;
    private final CurrentUser currentUser;

    public SettingsController(DainoDatabaseService store, CurrentUser currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @GetMapping
    public SettingsResponse settings() {
        currentUser.requireAdmin();
        return new SettingsResponse(store.registrationEnabled());
    }

    @PatchMapping
    public SettingsResponse update(@RequestBody SettingsRequest request) {
        currentUser.requireAdmin();
        store.updateRegistrationEnabled(request.registrationEnabled());
        return new SettingsResponse(store.registrationEnabled());
    }

    public record SettingsRequest(boolean registrationEnabled) {}
    public record SettingsResponse(boolean registrationEnabled) {}
}
