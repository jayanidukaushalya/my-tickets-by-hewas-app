package com.jayanidukaushalya.myticketsbyhewas.data.service;

import com.google.firebase.auth.FirebaseUser;

public interface AuthService {

    void signUpWithEmail(String email, String password, AuthCallback callback);

    void signInWithEmail(String email, String password, AuthCallback callback);

    void signInWithGoogle(String idToken, AuthCallback callback);

    void sendPasswordResetEmail(String email, PasswordResetCallback callback);

    FirebaseUser getCurrentUser();

    void signOut();

    void getIdToken(TokenCallback callback);

    interface AuthCallback {
        void onSuccess(AuthResult result);
        void onFailure(String errorMessage);
    }

    interface PasswordResetCallback {
        void onSuccess();
        void onFailure(String errorMessage);
    }

    interface TokenCallback {
        void onSuccess(String token);
        void onFailure(String errorMessage);
    }

    class AuthResult {
        private final FirebaseUser user;
        private final String token;

        public AuthResult(FirebaseUser user, String token) {
            this.user = user;
            this.token = token;
        }

        public FirebaseUser getUser() {
            return user;
        }

        public String getToken() {
            return token;
        }
    }
}
