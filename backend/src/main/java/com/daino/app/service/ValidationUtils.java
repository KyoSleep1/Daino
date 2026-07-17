package com.daino.app.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.domain.DomainValidationException;
import com.daino.app.domain.user.FullName;
import com.daino.app.domain.user.InstitutionalEmail;

public final class ValidationUtils {

    public static final String EMAIL_DOMAIN = InstitutionalEmail.DOMAIN;

    private static final Pattern STRONG_PASSWORD = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$");
    private static final Pattern CODE_PATTERN = Pattern.compile("^\\d{5}$");

    private ValidationUtils() {
    }

    public static String normalizeName(String raw) {
        return fullName(raw).value();
    }

    public static void validateFullName(String raw) {
        fullName(raw);
    }

    public static String validateInstitutionalEmail(String raw) {
        try {
            return InstitutionalEmail.of(raw).value();
        } catch (DomainValidationException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }

    public static void validateStrongPassword(String password) {
        if (!STRONG_PASSWORD.matcher(requireText(password, "Escribe una contraseña.")).matches()) {
            throw ApiException.badRequest("La contraseña debe tener mínimo 8 caracteres, mayúsculas, minúsculas y un número.");
        }
    }

    public static void validateVerificationCode(String code) {
        if (!CODE_PATTERN.matcher(requireText(code, "Escribe el código de verificación.")).matches()) {
            throw ApiException.badRequest("El código de verificación debe tener 5 dígitos.");
        }
    }

    public static String requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw ApiException.badRequest(message);
        }
        return value.trim();
    }

    public static String stripAccents(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private static FullName fullName(String raw) {
        try {
            return FullName.of(raw);
        } catch (DomainValidationException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }
}
