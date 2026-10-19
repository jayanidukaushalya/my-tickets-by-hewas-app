package com.jayanidukaushalya.myticketsbyhewas.data.model;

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

