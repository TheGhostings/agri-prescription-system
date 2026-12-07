package com.example.agri.common;

import java.util.UUID;

public final class TraceContext {
    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceContext() {
    }

    public static void set(String traceId) {
        HOLDER.set(traceId);
    }

    public static String get() {
        String traceId = HOLDER.get();
        if (traceId == null || traceId.isBlank()) {
            traceId = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            HOLDER.set(traceId);
        }
        return traceId;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
