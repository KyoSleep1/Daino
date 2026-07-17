package com.daino.app.model;

public class Subject {
    private final long id;
    private final String name;
    private final String code;
    private final int credits;
    private final String description;
    private final boolean active;

    public Subject(long id, String name, String code, int credits, String description, boolean active) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.credits = credits;
        this.description = description;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public int getCredits() {
        return credits;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

}
