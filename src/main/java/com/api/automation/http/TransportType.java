package com.api.automation.http;

import java.util.Locale;

public enum TransportType {
    PLAYWRIGHT,
    REST_ASSURED;

    public static TransportType from(String raw) {
        if (raw == null || raw.isBlank()) {
            return PLAYWRIGHT;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "rest-assured", "restassured", "rest_assured" -> REST_ASSURED;
            default -> PLAYWRIGHT;
        };
    }
}
