package com.daino.app.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.daino.app.controller.exception.ApiException;

public final class ValidationUtils {

    public static final String EMAIL_DOMAIN = "upsin.edu.mx";
    public static final List<String> CAREERS = List.of(
            "Ingenieria en Tecnologias de la Informacion e Innovacion Digital",
            "Ingenieria en Biotecnologia",
            "Ingenieria Mecatronica",
            "Ingenieria Biomedica",
            "Ingenieria en Logistica",
            "Ingenieria en Animacion y Efectos Visuales",
            "Ingenieria en Nanotecnologia",
            "Ingenieria en Energia y Desarrollo Sostenible",
            "Ingenieria Ambiental y Sustentabilidad",
            "Licenciatura en Terapia Fisica",
            "Licenciatura en Administracion");

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-zÁÉÍÓÚáéíóúÑñÜü' -]+$");
    private static final Pattern STRONG_PASSWORD = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$");
    private static final Pattern CODE_PATTERN = Pattern.compile("^\\d{5}$");

    private ValidationUtils() {
    }

    public static String normalizeName(String raw) {
        String collapsed = requireText(raw, "Escribe tu nombre completo.").replaceAll("\\s+", " ").trim();
        String[] words = collapsed.split(" ");
        StringBuilder normalized = new StringBuilder();
        for (String word : words) {
            if (!normalized.isEmpty()) {
                normalized.append(' ');
            }
            normalized.append(normalizeCompoundWord(word));
        }
        return normalized.toString();
    }

    public static void validateFullName(String raw) {
        String value = requireText(raw, "Escribe tu nombre completo.").replaceAll("\\s+", " ").trim();
        if (value.length() < 8 || value.length() > 75) {
            throw ApiException.badRequest("El nombre debe tener entre 8 y 75 caracteres.");
        }
        if (!NAME_PATTERN.matcher(value).matches()) {
            throw ApiException.badRequest("El nombre solo puede contener letras, espacios, guiones y apóstrofes.");
        }
        if (value.split(" ").length < 3) {
            throw ApiException.badRequest("Escribe tu nombre completo, mínimo 3 palabras.");
        }
    }

    public static String validateInstitutionalEmail(String raw) {
        String email = requireText(raw, "Escribe tu correo institucional.").toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw ApiException.badRequest("Ese correo no es válido.");
        }
        String domain = email.substring(email.indexOf('@') + 1);
        if (!EMAIL_DOMAIN.equals(domain)) {
            throw ApiException.badRequest("Usa un correo institucional @" + EMAIL_DOMAIN + ".");
        }
        return email;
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

    public static String validateCareer(String career) {
        String value = requireText(career, "Selecciona una carrera.");
        if (!CAREERS.contains(value)) {
            throw ApiException.badRequest("La carrera seleccionada no existe en el catálogo.");
        }
        return value;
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

    private static String normalizeCompoundWord(String word) {
        String[] parts = word.split("-", -1);
        StringBuilder normalized = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                normalized.append('-');
            }
            String part = parts[i];
            if (part.isEmpty()) {
                continue;
            }
            normalized.append(part.substring(0, 1).toUpperCase(Locale.forLanguageTag("es-MX")));
            if (part.length() > 1) {
                normalized.append(part.substring(1).toLowerCase(Locale.forLanguageTag("es-MX")));
            }
        }
        return normalized.toString();
    }
}
