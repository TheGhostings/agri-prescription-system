package com.example.agri.security;

import java.util.Map;
import java.util.Set;

public final class RolePermissions {
    private static final Map<String, Set<String>> ROLE_PERMISSIONS = Map.of(
            "FARMER", Set.of("consult:create", "knowledge:read", "prescription:read", "expert:appointment"),
            "AGRONOMIST", Set.of("consult:create", "knowledge:read", "prescription:read",
                    "prescription:review", "stats:read", "expert:appointment"),
            "ADMIN", Set.of("consult:create", "knowledge:read", "prescription:read",
                    "prescription:review", "stats:read", "expert:appointment", "system:manage")
    );

    private RolePermissions() {
    }

    public static Set<String> permissions(String role) {
        return ROLE_PERMISSIONS.getOrDefault(role, Set.of());
    }
}
