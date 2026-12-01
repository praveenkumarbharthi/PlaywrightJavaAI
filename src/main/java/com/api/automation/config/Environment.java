package com.api.automation.config;

import java.util.Locale;

public enum Environment {
    DEV("dev"),
    STAGING("staging"),
    PROD("prod");

    private final String id;

    Environment(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Environment from(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEV;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "staging", "stage", "stg" -> STAGING;
            case "prod", "production", "prd" -> PROD;
            default -> DEV;
        };
    }
}
