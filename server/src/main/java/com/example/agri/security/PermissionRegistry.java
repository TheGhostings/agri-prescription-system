package com.example.agri.security;

import org.springframework.http.HttpMethod;

import java.util.Map;

public final class PermissionRegistry {
    private static final Map<String, String> PERMISSIONS = Map.ofEntries(
            Map.entry("POST /api/v1/consult", "consult:create"),
            Map.entry("GET /api/v1/knowledge/search", "knowledge:read"),
            Map.entry("GET /api/v1/prescriptions/mine", "prescription:read"),
            Map.entry("GET /api/v1/prescriptions/", "prescription:read"),
            Map.entry("POST /api/v1/prescriptions/", "prescription:review"),
            Map.entry("GET /api/v1/tools/weather", "consult:create"),
            Map.entry("POST /api/v1/tools/appointments", "expert:appointment"),
            Map.entry("GET /api/v1/tools/appointments", "expert:appointment"),
            Map.entry("GET /api/v1/stats/overview", "stats:read"),
            Map.entry("GET /api/v1/stats/export", "stats:read"),
            Map.entry("GET /api/v1/handoffs", "handoff:read"),
            Map.entry("GET /api/v1/handoffs/mine", "handoff:read"),
            Map.entry("GET /api/v1/handoffs/", "handoff:read"),
            Map.entry("POST /api/v1/handoffs/", "handoff:reply"),
            Map.entry("GET /api/v1/admin/", "system:manage"),
            Map.entry("PUT /api/v1/admin/", "system:manage")
    );

    private PermissionRegistry() {
    }

    public static String required(String method, String path) {
        String exact = method + " " + path;
        String permission = PERMISSIONS.get(exact);
        if (permission != null) {
            return permission;
        }
        for (Map.Entry<String, String> entry : PERMISSIONS.entrySet()) {
            String key = entry.getKey();
            String keyMethod = key.substring(0, key.indexOf(' '));
            String keyPath = key.substring(key.indexOf(' ') + 1);
            if (keyMethod.equals(method) && keyPath.endsWith("/") && path.startsWith(keyPath)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static boolean isGet(HttpMethod method) {
        return HttpMethod.GET.equals(method);
    }
}
