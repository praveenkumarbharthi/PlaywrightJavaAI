package com.api.automation.client;

import com.api.automation.http.HttpExchange;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Locale;
import java.util.Map;

public final class ApiResponse<T> {
    private final HttpExchange exchange;
    private final T body;

    ApiResponse(HttpExchange exchange, T body) {
        this.exchange = exchange;
        this.body = body;
    }

    public int status() {
        return exchange.status();
    }

    public Map<String, String> headers() {
        return exchange.responseHeaders();
    }

    public T body() {
        return body;
    }

    public JsonNode json() {
        return exchange.jsonBody();
    }

    public String rawBody() {
        return exchange.rawBody();
    }

    public long elapsedMs() {
        return exchange.elapsedMs();
    }

    public String correlationId() {
        return exchange.correlationId();
    }

    public HttpExchange exchange() {
        return exchange;
    }

    public boolean isSuccessful() {
        return status() >= 200 && status() < 300;
    }

    public T requireSuccess() {
        if (!isSuccessful()) {
            throw new IllegalStateException("Expected a successful response but received HTTP " + status()
                    + " (correlationId=" + correlationId() + "): " + rawBody());
        }
        return body;
    }

    public String header(String name) {
        if (name == null) {
            return null;
        }
        String value = headers().get(name);
        return value != null ? value : headers().get(name.toLowerCase(Locale.ROOT));
    }
}
