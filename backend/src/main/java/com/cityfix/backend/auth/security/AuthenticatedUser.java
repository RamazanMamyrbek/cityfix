package com.cityfix.backend.auth.security;

import com.cityfix.backend.users.entity.Role;

public record AuthenticatedUser(
        Long id,
        String email,
        Role role
) {

    public boolean isCitizen() {
        return role == Role.CITIZEN;
    }

    public boolean isEmployee() {
        return role == Role.EMPLOYEE;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
