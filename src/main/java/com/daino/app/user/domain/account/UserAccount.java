package com.daino.app.user.domain.account;

import com.daino.app.shared.domain.DomainValidationException;
import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;

public abstract class UserAccount {

  private final long id;
  private final FullName name;
  private final InstitutionalEmail email;
  private final String passwordHash;
  private final boolean active;

  protected UserAccount(long id, FullName name, InstitutionalEmail email, String passwordHash,
      boolean active) {
    if (id <= 0 || name == null || email == null || passwordHash == null) {
      throw new DomainValidationException("La cuenta de usuario no es válida.");
    }
    this.id = id;
    this.name = name;
    this.email = email;
    this.passwordHash = passwordHash;
    this.active = active;
  }

  public abstract UserRole role();

  public UserAccount activate() {
    return withActive(true);
  }

  public UserAccount deactivate() {
    return withActive(false);
  }

  protected abstract UserAccount withActive(boolean active);

  public long id() {
    return id;
  }

  public FullName name() {
    return name;
  }

  public InstitutionalEmail email() {
    return email;
  }

  public String passwordHash() {
    return passwordHash;
  }

  public boolean active() {
    return active;
  }
}
