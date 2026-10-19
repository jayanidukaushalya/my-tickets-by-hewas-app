package com.jayanidukaushalya.myticketsbyhewas.data.model;

/**
 * Better Auth sign-in payload for Bearer token auth.
 * Endpoint: POST /api/auth/sign-in/email
 */
public class AdminSignInRequest {
    private final String email;
    private final String password;

    public AdminSignInRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}

