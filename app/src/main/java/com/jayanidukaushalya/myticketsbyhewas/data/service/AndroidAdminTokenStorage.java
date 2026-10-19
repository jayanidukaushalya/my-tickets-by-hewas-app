package com.jayanidukaushalya.myticketsbyhewas.data.service;

import android.content.Context;

import java.io.IOException;
import java.security.GeneralSecurityException;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

/**
 * Stores the Better Auth bearer token used for admin API calls.
 * Uses EncryptedSharedPreferences for secure-at-rest token storage.
 */
public class AndroidAdminTokenStorage implements TokenStorage {

    private static final String PREFS_FILE_NAME = "admin_auth_token_prefs";
    private static final String TOKEN_KEY = "admin_bearer_token";

    private final android.content.SharedPreferences sharedPreferences;

    public AndroidAdminTokenStorage(Context context) throws TokenStorageException {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            this.sharedPreferences = EncryptedSharedPreferences.create(
                    context,
                    PREFS_FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            throw new TokenStorageException("Failed to initialize secure admin token storage", e);
        }
    }

    @Override
    public void saveToken(String token) throws TokenStorageException {
        if (token == null || token.isEmpty()) {
            throw new TokenStorageException("Token cannot be null or empty");
        }
        try {
            sharedPreferences.edit()
                    .putString(TOKEN_KEY, token)
                    .apply();
        } catch (Exception e) {
            throw new TokenStorageException("Failed to save admin token", e);
        }
    }

    @Override
    public String getToken() throws TokenStorageException {
        try {
            return sharedPreferences.getString(TOKEN_KEY, null);
        } catch (Exception e) {
            throw new TokenStorageException("Failed to retrieve admin token", e);
        }
    }

    @Override
    public void clearToken() throws TokenStorageException {
        try {
            sharedPreferences.edit()
                    .remove(TOKEN_KEY)
                    .apply();
        } catch (Exception e) {
            throw new TokenStorageException("Failed to clear admin token", e);
        }
    }
}

