package com.daino.app.domain.user;

import java.util.Locale;
import java.util.regex.Pattern;

import com.daino.app.domain.DomainValidationException;

public record FullName(String value) {
    private static final Locale SPANISH = Locale.forLanguageTag("es-MX");
    private static final Pattern ALLOWED_CHARACTERS =
            Pattern.compile("^[A-Za-zÁÉÍÓÚáéíóúÑñÜü' -]+$");

    public FullName {
        String candidate = requireText(value, "Escribe tu nombre completo.")
                .replaceAll("\\s+", " ");
        if (candidate.length() < 8 || candidate.length() > 75) {
            throw new DomainValidationException("El nombre debe tener entre 8 y 75 caracteres.");
        }
        if (!ALLOWED_CHARACTERS.matcher(candidate).matches()) {
            throw new DomainValidationException(
                    "El nombre solo puede contener letras, espacios, guiones y apóstrofes.");
        }
        if (candidate.split(" ").length < 3) {
            throw new DomainValidationException("Escribe tu nombre completo, mínimo 3 palabras.");
        }
        value = normalize(candidate);
    }

    public static FullName of(String value) {
        return new FullName(value);
    }

    private static String normalize(String value) {
        StringBuilder result = new StringBuilder();
        for (String word : value.split(" ")) {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            String[] parts = word.split("-", -1);
            for (int index = 0; index < parts.length; index++) {
                if (index > 0) {
                    result.append('-');
                }
                if (!parts[index].isEmpty()) {
                    result.append(parts[index].substring(0, 1).toUpperCase(SPANISH));
                    if (parts[index].length() > 1) {
                        result.append(parts[index].substring(1).toLowerCase(SPANISH));
                    }
                }
            }
        }
        return result.toString();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(message);
        }
        return value.strip();
    }

    @Override
    public String toString() {
        return value;
    }
}
