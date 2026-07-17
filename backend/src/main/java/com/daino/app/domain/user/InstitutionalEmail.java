package com.daino.app.domain.user;

import java.util.Locale;
import java.util.regex.Pattern;

import com.daino.app.domain.DomainValidationException;

public record InstitutionalEmail(String value) {
    public static final String DOMAIN = "upsin.edu.mx";
    private static final Pattern FORMAT =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public InstitutionalEmail {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("Escribe tu correo institucional.");
        }
        value = value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > 100 || !FORMAT.matcher(value).matches()) {
            throw new DomainValidationException("Ese correo no es válido.");
        }
        if (!value.endsWith("@" + DOMAIN)) {
            throw new DomainValidationException("Usa un correo institucional @" + DOMAIN + ".");
        }
    }

    public static InstitutionalEmail of(String value) {
        return new InstitutionalEmail(value);
    }

    public String localPart() {
        return value.substring(0, value.indexOf('@'));
    }

    @Override
    public String toString() {
        return value;
    }
}
