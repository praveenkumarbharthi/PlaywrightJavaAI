package com.api.automation.auth;

import java.util.Map;

public record ApiKeyAuth(String headerName, String apiKey) implements AuthStrategy {

    public ApiKeyAuth {
        if (headerName == null || headerName.isBlank()) {
            throw new IllegalArgumentException("headerName is required");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey is required");
        }
    }

    @Override
    public Map<String, String> headers() {
        return Map.of(headerName, apiKey);
    }
}
