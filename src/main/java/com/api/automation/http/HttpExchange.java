package com.api.automation.http;

import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIResponse;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class HttpExchange {

    private final HttpRequestSpec request;
    private final int status;
    private final Map<String, String> responseHeaders;
    private final String rawBody;
    private final JsonNode jsonBody;
    private final long elapsedMs;
    private final String correlationId;

    public HttpExchange(
            HttpRequestSpec request,
            int status,
            Map<String, String> responseHeaders,
            String rawBody,
            JsonNode jsonBody,
            long elapsedMs,
            String correlationId
    ) {
        this.request = request;
        this.status = status;
        this.responseHeaders = responseHeaders;
        this.rawBody = rawBody;
        this.jsonBody = jsonBody;
        this.elapsedMs = elapsedMs;
        this.correlationId = correlationId;
    }

    public static HttpExchange from(HttpRequestSpec request, APIResponse response, long elapsedMs, String correlationId) {
        String rawBody = response.text();
        Map<String, String> headers = normalizeHeaders(response.headers());
        return new HttpExchange(request, response.status(), headers, rawBody, parseJson(rawBody), elapsedMs, correlationId);
    }

    public static HttpExchange of(
            HttpRequestSpec request,
            int status,
            Map<String, String> responseHeaders,
            String rawBody,
            long elapsedMs,
            String correlationId
    ) {
        Map<String, String> headers = normalizeHeaders(responseHeaders);
        return new HttpExchange(request, status, headers, rawBody, parseJson(rawBody), elapsedMs, correlationId);
    }

    public HttpRequestSpec request() {
        return request;
    }

    public int status() {
        return status;
    }

    public Map<String, String> responseHeaders() {
        return responseHeaders;
    }

    public String rawBody() {
        return rawBody;
    }

    public JsonNode jsonBody() {
        return jsonBody;
    }

    public boolean json() {
        return jsonBody != null && !jsonBody.isMissingNode() && !jsonBody.isNull();
    }

    public long elapsedMs() {
        return elapsedMs;
    }

    public String correlationId() {
        return correlationId;
    }

    private static Map<String, String> normalizeHeaders(Map<String, String> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        Map<String, String> normalized = new LinkedHashMap<>();
        source.forEach((name, value) -> {
            if (name != null) {
                normalized.put(name.toLowerCase(Locale.ROOT), value);
            }
        });
        return Map.copyOf(normalized);
    }

    private static JsonNode parseJson(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return null;
        }
        try {
            return JsonSupport.mapper().readTree(rawBody);
        } catch (Exception ignored) {
            return null;
        }
    }
}
