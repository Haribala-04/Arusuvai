package com.arusuvai.entity;

public enum RoleName {
    ROLE_CUSTOMER,
    ROLE_OWNER,
    ROLE_ADMIN;

    /** "ROLE_OWNER" -> "OWNER" (the form used in API payloads). */
    public String shortName() {
        return name().substring(5);
    }

    public static RoleName fromShortName(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Role is required");
        }
        return RoleName.valueOf("ROLE_" + value.trim().toUpperCase());
    }
}
