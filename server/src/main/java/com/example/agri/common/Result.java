package com.example.agri.common;

public record Result<T>(int code, String message, T data, String traceId) {
    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "success", data, TraceContext.get());
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null, TraceContext.get());
    }
}
