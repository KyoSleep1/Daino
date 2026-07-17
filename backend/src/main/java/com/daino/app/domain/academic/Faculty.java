package com.daino.app.domain.academic;

import java.util.Locale;

import com.daino.app.domain.DomainValidationException;

public final class Faculty {
    private final long id;
    private final String name;
    private final String acronym;
    private final boolean active;

    private Faculty(long id, String name, String acronym, boolean active) {
        this.id = id;
        this.name = validate(name, 120, "El nombre de la facultad es obligatorio.");
        this.acronym = validate(acronym, 15, "Las siglas son obligatorias.").toUpperCase(Locale.ROOT);
        this.active = active;
    }

    public static Faculty create(String name, String acronym) {
        return new Faculty(0, name, acronym, true);
    }

    public static Faculty restore(long id, String name, String acronym, boolean active) {
        if (id <= 0) {
            throw new DomainValidationException("La facultad debe tener un identificador válido.");
        }
        return new Faculty(id, name, acronym, active);
    }

    public Faculty withId(long value) { return restore(value, name, acronym, active); }
    public Faculty update(String newName, String newAcronym) { return new Faculty(id, newName, newAcronym, active); }
    public Faculty activate() { return new Faculty(id, name, acronym, true); }
    public Faculty deactivate() { return new Faculty(id, name, acronym, false); }
    public long id() { return id; }
    public String name() { return name; }
    public String acronym() { return acronym; }
    public boolean active() { return active; }

    private static String validate(String value, int max, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(message);
        }
        String clean = value.strip().replaceAll("\\s+", " ");
        if (clean.length() > max) {
            throw new DomainValidationException(message);
        }
        return clean;
    }
}
