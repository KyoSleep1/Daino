package com.daino.app.model;

public class Faculty {
    private long id;
    private String name;
    private String acronym;
    private boolean active;

    public Faculty() {
    }

    public Faculty(long id, String name, String acronym, boolean active) {
        this.id = id;
        this.name = name;
        this.acronym = acronym;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAcronym() {
        return acronym;
    }

    public void setAcronym(String acronym) {
        this.acronym = acronym;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
