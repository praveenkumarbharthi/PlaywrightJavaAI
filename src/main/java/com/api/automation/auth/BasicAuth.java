package com.api.automation.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

public record BasicAuth(String username, String password) implements AuthStrategy {

    public BasicAuth {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username is required");
        }
        if (password == null) {
            throw new IllegalArgumentException("password is required");
        }
    }

    @Override
    public Map<String, String> headers() {
        String credentials = username + ":" + password;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return Map.of("Authorization", "Basic " + encoded);
    }
}
