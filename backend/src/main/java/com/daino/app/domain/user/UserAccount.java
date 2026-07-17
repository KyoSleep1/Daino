package com.daino.app.domain.user;

public final class UserAccount {
    private final long id;
    private final FullName name;
    private final InstitutionalEmail email;
    private final String passwordHash;
    private final UserRole role;
    private final StudentNumber studentNumber;
    private final String facultyName;
    private final Integer term;
    private final String academicArea;
    private final boolean active;

    public UserAccount(long id, FullName name, InstitutionalEmail email, String passwordHash,
            UserRole role, StudentNumber studentNumber, String facultyName, Integer term,
            String academicArea, boolean active) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.studentNumber = studentNumber;
        this.facultyName = facultyName;
        this.term = term;
        this.academicArea = academicArea;
        this.active = active;
    }

    public long id() { return id; }
    public FullName name() { return name; }
    public InstitutionalEmail email() { return email; }
    public String passwordHash() { return passwordHash; }
    public UserRole role() { return role; }
    public StudentNumber studentNumber() { return studentNumber; }
    public String facultyName() { return facultyName; }
    public Integer term() { return term; }
    public String academicArea() { return academicArea; }
    public boolean active() { return active; }

    public UserAccount activate() {
        return copy(true);
    }

    public UserAccount deactivate() {
        return copy(false);
    }

    private UserAccount copy(boolean newActive) {
        return new UserAccount(id, name, email, passwordHash, role, studentNumber,
                facultyName, term, academicArea, newActive);
    }
}
