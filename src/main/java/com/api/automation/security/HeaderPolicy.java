package com.api.automation.security;

import java.util.Locale;
import java.util.Set;

public final class HeaderPolicy {
    private static final Set<String> SKIP_ON_GENERATE = Set.of(
            "content-length",
            "host",
            "connection",
            "accept-encoding",
            "content-encoding",
            "transfer-encoding",
            "keep-alive",
            "proxy-connection"
    );

    private static final Set<String> SENSITIVE = Set.of(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key",
            "api-key",
            "x-auth-token",
            "x-access-token",
            "x-csrf-token"
    );

    private HeaderPolicy() {
    }

    public static boolean skipOnGenerate(String name) {
        return SKIP_ON_GENERATE.contains(normalize(name));
    }

    public static boolean sensitive(String name) {
        String normalized = normalize(name);
        if (SENSITIVE.contains(normalized)) {
            return true;
        }
        return normalized.contains("token") || normalized.contains("secret") || normalized.contains("password");
    }

    public static String secretEnvName(String headerName) {
        return "API_" + headerName.trim().toUpperCase(Locale.ROOT).replace('-', '_');
    }

    private static String normalize(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT).trim();
    }
}
