package com.daino.app.domain.system;

public record ApplicationSettings(boolean studentSelfRegistrationEnabled) {
    public ApplicationSettings withStudentSelfRegistration(boolean enabled) {
        return new ApplicationSettings(enabled);
    }
}
