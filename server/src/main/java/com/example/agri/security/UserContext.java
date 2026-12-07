package com.example.agri.security;

public final class UserContext {
    private record Principal(Long userId, String username, String role) {
    }

    private static final ThreadLocal<Principal> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId, String username, String role) {
        HOLDER.set(new Principal(userId, username, role));
    }

    public static Long userId() {
        Principal p = HOLDER.get();
        return p == null ? 0L : p.userId();
    }

    public static String username() {
        Principal p = HOLDER.get();
        return p == null ? "anonymous" : p.username();
    }

    public static String role() {
        Principal p = HOLDER.get();
        return p == null ? "ANONYMOUS" : p.role();
    }

    public static boolean hasRole(String... roles) {
        String current = role();
        for (String role : roles) {
            if (role.equals(current)) {
                return true;
            }
        }
        return false;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
