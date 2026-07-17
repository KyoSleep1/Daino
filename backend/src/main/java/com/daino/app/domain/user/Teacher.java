package com.daino.app.domain.user;

import com.daino.app.domain.DomainValidationException;

public final class Teacher {
    private final long userId;
    private final FullName name;
    private final InstitutionalEmail email;
    private final String academicArea;
    private final String biography;
    private final String contact;
    private final boolean active;

    public Teacher(long userId, FullName name, InstitutionalEmail email, String academicArea,
            String biography, String contact, boolean active) {
        if (userId <= 0) {
            throw new DomainValidationException("El profesor debe tener un identificador válido.");
        }
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.academicArea = text(academicArea, "El área académica es obligatoria.", 80);
        this.biography = optionalText(biography, "La biografía no puede exceder 500 caracteres.", 500);
        this.contact = optionalText(contact, "El contacto no puede exceder 80 caracteres.", 80);
        this.active = active;
    }

    public Teacher updateProfile(FullName newName, String newAcademicArea, String newBiography,
            String newContact) {
        return new Teacher(userId, newName, email, newAcademicArea, newBiography, newContact, active);
    }

    public long userId() { return userId; }
    public FullName name() { return name; }
    public InstitutionalEmail email() { return email; }
    public String academicArea() { return academicArea; }
    public String biography() { return biography; }
    public String contact() { return contact; }
    public boolean active() { return active; }

    private static String text(String value, String message, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(message);
        }
        return optionalText(value, message, maxLength);
    }

    private static String optionalText(String value, String message, int maxLength) {
        String clean = value == null ? "" : value.strip();
        if (clean.length() > maxLength) {
            throw new DomainValidationException(message);
        }
        return clean;
    }
}
