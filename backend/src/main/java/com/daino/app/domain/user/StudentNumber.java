package com.daino.app.domain.user;

import com.daino.app.domain.DomainValidationException;

public record StudentNumber(String value) {
    public StudentNumber {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("La matrícula es obligatoria.");
        }
        value = value.strip();
        if (value.length() > 30 || !value.matches("\\d+")) {
            throw new DomainValidationException("La matrícula debe contener únicamente números.");
        }
    }

    public static StudentNumber of(String value) {
        return new StudentNumber(value);
    }

    public static StudentNumber from(InstitutionalEmail email) {
        return of(email.localPart());
    }

    @Override
    public String toString() {
        return value;
    }
}
