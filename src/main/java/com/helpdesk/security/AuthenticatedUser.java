package com.helpdesk.security;

import com.helpdesk.enums.Role;

/** Principal attaché à chaque requête authentifiée. */
public record AuthenticatedUser(Long id, String email, Role role) {

    public boolean isStaff() {
        return role != Role.UTILISATEUR;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
