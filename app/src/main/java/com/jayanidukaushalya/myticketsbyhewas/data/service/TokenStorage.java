package com.jayanidukaushalya.myticketsbyhewas.data.service;

public interface TokenStorage {

    void saveToken(String token) throws TokenStorageException;

    String getToken() throws TokenStorageException;

    void clearToken() throws TokenStorageException;

    class TokenStorageException extends Exception {
        public TokenStorageException(String message) {
            super(message);
        }

        public TokenStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
