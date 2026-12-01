package com.api.automation.auth;

import java.util.Map;

public record BearerTokenAuth(String token) implements AuthStrategy {

    public BearerTokenAuth {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("token is required");
        }
    }

    @Override
    public Map<String, String> headers() {
        return Map.of("Authorization", "Bearer " + token);
    }
}
