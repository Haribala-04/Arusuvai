package com.arusuvai.security;

import com.arusuvai.entity.RoleName;

/** The authenticated caller, available in controllers via {@code @AuthenticationPrincipal}. */
public record AuthUser(Long id, String email, RoleName role) {

    public boolean isAdmin() {
        return role == RoleName.ROLE_ADMIN;
    }

    public boolean isOwner() {
        return role == RoleName.ROLE_OWNER;
    }

    public boolean isCustomer() {
        return role == RoleName.ROLE_CUSTOMER;
    }
}
