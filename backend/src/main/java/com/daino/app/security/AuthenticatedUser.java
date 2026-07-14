package com.daino.app.security;

import com.daino.app.model.Role;

public record AuthenticatedUser(long id, Role role) {

    public boolean isAdmin() {
        return role == Role.admin;
    }
}
