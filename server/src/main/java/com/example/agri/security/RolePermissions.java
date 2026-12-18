package com.example.agri.security;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RolePermissions {
    private static final Map<String, Set<String>> ROLE_PERMISSIONS = Map.of(
            "FARMER", Set.of("consult:create", "knowledge:read", "prescription:read",
                    "expert:appointment", "handoff:read", "handoff:reply"),
            "AGRONOMIST", Set.of("consult:create", "knowledge:read", "prescription:read",
                    "prescription:review", "stats:read", "expert:appointment",
                    "handoff:read", "handoff:reply", "handoff:handle"),
            "ADMIN", Set.of("consult:create", "knowledge:read", "prescription:read",
                    "prescription:review", "stats:read", "expert:appointment", "system:manage",
                    "handoff:read", "handoff:reply", "handoff:handle")
    );

    public static final Set<String> ROLES = ROLE_PERMISSIONS.keySet();

    private RolePermissions() {
    }

    public static Set<String> permissions(String role) {
        return ROLE_PERMISSIONS.getOrDefault(role, Set.of());
    }

    public static Map<String, List<String>> asMap() {
        Map<String, List<String>> result = new LinkedHashMap<>();
        ROLE_PERMISSIONS.forEach((role, perms) ->
                result.put(role, new ArrayList<>(perms)));
        return result;
    }
}
