package com.daino.app.domain.academic;

import com.daino.app.domain.DomainValidationException;

public final class Subject {
    private final long id;
    private final String name;
    private final SubjectCode code;
    private final int credits;
    private final String description;
    private final boolean active;

    private Subject(long id, String name, SubjectCode code, int credits, String description,
            boolean active) {
        this.id = id;
        this.name = validateName(name);
        this.code = code;
        this.credits = validateCredits(credits);
        this.description = validateDescription(description);
        this.active = active;
    }

    public static Subject create(String name, SubjectCode code, int credits, String description) {
        return new Subject(0, name, code, credits, description, true);
    }

    public static Subject restore(long id, String name, SubjectCode code, int credits,
            String description, boolean active) {
        if (id <= 0) {
            throw new DomainValidationException("La materia persistida debe tener un identificador válido.");
        }
        return new Subject(id, name, code, credits, description, active);
    }

    public Subject withId(long newId) {
        return restore(newId, name, code, credits, description, active);
    }

    public Subject update(String newName, SubjectCode newCode, int newCredits,
            String newDescription) {
        return new Subject(id, newName, newCode, newCredits, newDescription, active);
    }

    public Subject activate() {
        return new Subject(id, name, code, credits, description, true);
    }

    public Subject deactivate() {
        return new Subject(id, name, code, credits, description, false);
    }

    public long id() { return id; }
    public String name() { return name; }
    public SubjectCode code() { return code; }
    public int credits() { return credits; }
    public String description() { return description; }
    public boolean active() { return active; }

    private static String validateName(String value) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("El nombre de la materia es obligatorio.");
        }
        String clean = value.strip().replaceAll("\\s+", " ");
        if (clean.length() > 120) {
            throw new DomainValidationException("El nombre de la materia no puede exceder 120 caracteres.");
        }
        return clean;
    }

    private static int validateCredits(int value) {
        if (value < 0) {
            throw new DomainValidationException("Los créditos no pueden ser negativos.");
        }
        return value;
    }

    private static String validateDescription(String value) {
        String clean = value == null ? "" : value.strip();
        if (clean.length() > 500) {
            throw new DomainValidationException("La descripción no puede exceder 500 caracteres.");
        }
        return clean;
    }
}
