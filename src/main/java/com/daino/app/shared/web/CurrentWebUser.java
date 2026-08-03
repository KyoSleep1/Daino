package com.daino.app.shared.web;

import com.daino.app.shared.domain.DomainNotFoundException;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CurrentWebUser {

  private final UserRepository users;

  public CurrentWebUser(UserRepository users) {
    this.users = users;
  }

  public UserAccount require(Authentication authentication) {
    if (authentication == null || !authentication.isAuthenticated()) {
      throw new DomainNotFoundException("No existe una sesión autenticada.");
    }
    InstitutionalEmail email = InstitutionalEmail.of(authentication.getName());
    return users.findByEmail(email)
        .orElseThrow(() -> new DomainNotFoundException("El usuario autenticado no existe."));
  }
}
