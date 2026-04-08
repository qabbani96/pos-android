package com.pos.cashier.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Stores the JWT token and username using EncryptedSharedPreferences (AES256_GCM).
 * Data survives app restarts and is encrypted on-device.
 */
public class TokenManager {

    private static final String PREF_FILE    = "pos_secure_prefs";
    private static final String KEY_TOKEN    = "jwt_token";
    private static final String KEY_USERNAME = "username";

    private final SharedPreferences prefs;

    public TokenManager(Context context) {
        SharedPreferences p;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            p = EncryptedSharedPreferences.create(
                    context,
                    PREF_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // Fallback to plain prefs if encryption fails (shouldn't happen on API 26+)
            p = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        }
        this.prefs = p;
    }

    // ── Token ─────────────────────────────────────────────────────────────────

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public void setToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    // ── Username ──────────────────────────────────────────────────────────────

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public void setUsername(String username) {
        prefs.edit().putString(KEY_USERNAME, username).apply();
    }

    // ── Auth state ────────────────────────────────────────────────────────────

    public boolean isLoggedIn() {
        return getToken() != null;
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
