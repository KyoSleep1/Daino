package com.daino.app.security;

import com.daino.app.domain.Role;

public record AuthenticatedUser(long id, Role role) {

    public boolean isAdmin() {
        return role == Role.admin;
    }
}
