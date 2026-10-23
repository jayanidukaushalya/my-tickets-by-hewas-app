package com.jayanidukaushalya.myticketsbyhewas.data.remote;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import retrofit2.Response;

public final class ApiErrors {

    private ApiErrors() {}

    public static String read(Response<?> response, String fallback) {
        if (response.errorBody() == null) return fallback;
        try {
            JsonObject body = JsonParser.parseString(response.errorBody().string()).getAsJsonObject();
            String error = stringField(body, "error");
            if (error == null) error = stringField(body, "message");
            return error != null ? error : fallback;
        } catch (IOException | RuntimeException e) {
            return fallback;
        }
    }

    private static String stringField(JsonObject body, String name) {
        JsonElement value = body.get(name);
        if (value == null || !value.isJsonPrimitive()) return null;
        String text = value.getAsString();
        return text.isEmpty() ? null : text;
    }
}
