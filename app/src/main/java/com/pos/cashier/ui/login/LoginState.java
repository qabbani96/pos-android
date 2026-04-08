package com.pos.cashier.ui.login;

/**
 * Replaces Kotlin sealed class LoginState.
 * Use instanceof checks:  if (state instanceof LoginState.Loading) { ... }
 */
public abstract class LoginState {

    private LoginState() {}

    public static final class Idle    extends LoginState {}
    public static final class Loading extends LoginState {}
    public static final class Success extends LoginState {}

    public static final class Error extends LoginState {
        public final String message;
        public Error(String message) { this.message = message; }
    }

    // ── Factory helpers ───────────────────────────────────────────────────────

    public static LoginState idle()              { return new Idle(); }
    public static LoginState loading()           { return new Loading(); }
    public static LoginState success()           { return new Success(); }
    public static LoginState error(String msg)   { return new Error(msg); }
}
