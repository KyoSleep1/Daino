package com.daino.app.user.domain.account;

import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;

public final class Administrator extends UserAccount {

  public Administrator(long id, FullName name, InstitutionalEmail email, String passwordHash,
      boolean active) {
    super(id, name, email, passwordHash, active);
  }

  @Override
  public UserRole role() {
    return UserRole.ADMIN;
  }

  @Override
  protected Administrator withActive(boolean active) {
    return new Administrator(id(), name(), email(), passwordHash(), active);
  }
}
