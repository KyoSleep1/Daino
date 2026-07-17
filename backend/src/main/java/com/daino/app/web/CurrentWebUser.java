package com.daino.app.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.daino.app.domain.DomainNotFoundException;
import com.daino.app.domain.user.InstitutionalEmail;
import com.daino.app.domain.user.UserAccount;
import com.daino.app.domain.user.UserRepository;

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
