package com.pos.cashier.data.repository;

/**
 * Generic result wrapper — replaces Kotlin sealed class Result<T>.
 * Usage:
 *   if (result instanceof Result.Success) { T data = ((Result.Success<T>) result).data; }
 *   if (result instanceof Result.Error)   { String msg = ((Result.Error<?>) result).message; }
 */
public abstract class Result<T> {

    private Result() {}

    // ── Subtypes ──────────────────────────────────────────────────────────────

    public static final class Success<T> extends Result<T> {
        public final T data;
        public Success(T data) { this.data = data; }
    }

    public static final class Error<T> extends Result<T> {
        public final String message;
        public Error(String message) { this.message = message; }
    }

    // ── Factory helpers ───────────────────────────────────────────────────────

    public static <T> Result<T> success(T data)      { return new Success<>(data); }
    public static <T> Result<T> error(String message) { return new Error<>(message); }
}
