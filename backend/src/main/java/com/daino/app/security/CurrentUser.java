package com.daino.app.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.daino.app.controller.exception.ApiException;

@Component
public class CurrentUser {

    public AuthenticatedUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw ApiException.forbidden("Debes iniciar sesión.");
        }
        return user;
    }

    public AuthenticatedUser requireAdmin() {
        AuthenticatedUser user = get();
        if (!user.isAdmin()) {
            throw ApiException.forbidden("Solo un administrador puede realizar esta acción.");
        }
        return user;
    }

    public AuthenticatedUser requireSelfOrAdmin(long userId) {
        AuthenticatedUser user = get();
        if (!user.isAdmin() && user.id() != userId) {
            throw ApiException.forbidden("No tienes permiso para modificar este usuario.");
        }
        return user;
    }
}
