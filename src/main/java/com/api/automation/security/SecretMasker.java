package com.api.automation.security;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class SecretMasker {
    private static final String MASK = "***";
    private static final Pattern JSON_SECRET = Pattern.compile(
            "(?i)(\"(?:access_token|refresh_token|id_token|client_secret|clientSecret|private_key|privateKey|token|password|secret|apiKey|api_key)\"\\s*:\\s*\")([^\"]*)(\")"
    );
    private static final Pattern BEARER = Pattern.compile("(?i)(bearer\\s+)([a-z0-9._\\-+=/]+)");
    private static final Pattern BASIC = Pattern.compile("(?i)(basic\\s+)([a-z0-9+/=]{8,})");
    private static final Pattern QUERY_SECRET = Pattern.compile(
            "(?i)([?&](?:access_token|refresh_token|id_token|token|api_key|apikey|key|secret|client_secret|password|auth|sig|signature)=)([^&#\\s]+)"
    );

    private SecretMasker() {
    }

    public static Map<String, String> headers(Map<String, String> headers) {
        Map<String, String> masked = new LinkedHashMap<>();
        if (headers == null) {
            return masked;
        }
        headers.forEach((name, value) -> masked.put(name, headerValue(name, value)));
        return masked;
    }

    public static String headerValue(String name, String value) {
        if (value == null) {
            return null;
        }
        return HeaderPolicy.sensitive(name) ? MASK : value;
    }

    public static String url(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        return QUERY_SECRET.matcher(url).replaceAll("$1" + MASK);
    }

    public static String body(String body) {
        if (body == null || body.isBlank()) {
            return body;
        }
        String masked = JSON_SECRET.matcher(body).replaceAll("$1" + MASK + "$3");
        masked = BEARER.matcher(masked).replaceAll("$1" + MASK);
        return BASIC.matcher(masked).replaceAll("$1" + MASK);
    }

    public static String truncate(String body, int maxChars) {
        if (body == null || maxChars < 0 || body.length() <= maxChars) {
            return body;
        }
        return body.substring(0, maxChars) + "...(truncated)";
    }
}
