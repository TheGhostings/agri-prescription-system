package com.example.agri.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PermissionRegistryTest {

    @Test
    void exportEndpointRequiresStatsPermission() {
        assertEquals("stats:read", PermissionRegistry.required("GET", "/api/v1/stats/export"));
        assertEquals("stats:read", PermissionRegistry.required("GET", "/api/v1/stats/overview"));
    }

    @Test
    void farmerCannotReadStatsButAgronomistCan() {
        assertFalse(RolePermissions.permissions("FARMER").contains("stats:read"));
        assertTrue(RolePermissions.permissions("AGRONOMIST").contains("stats:read"));
        assertTrue(RolePermissions.permissions("ADMIN").contains("system:manage"));
    }

    @Test
    void handoffPermissionsAreRegistered() {
        assertEquals("handoff:read", PermissionRegistry.required("GET", "/api/v1/handoffs"));
        assertEquals("handoff:read", PermissionRegistry.required("GET", "/api/v1/handoffs/1"));
        assertEquals("handoff:reply", PermissionRegistry.required("POST", "/api/v1/handoffs/1/reply"));

        assertTrue(RolePermissions.permissions("FARMER").contains("handoff:read"));
        assertTrue(RolePermissions.permissions("FARMER").contains("handoff:reply"));
        assertFalse(RolePermissions.permissions("FARMER").contains("handoff:handle"));
        assertTrue(RolePermissions.permissions("AGRONOMIST").contains("handoff:handle"));
        assertTrue(RolePermissions.permissions("ADMIN").contains("handoff:handle"));
    }
}
