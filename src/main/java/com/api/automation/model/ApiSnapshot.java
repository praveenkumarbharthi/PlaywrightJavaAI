package com.api.automation.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

public final class ApiSnapshot {
    private final ParsedCurl request;
    private final int status;
    private final Map<String, String> responseHeaders;
    private final String rawBody;
    private final JsonNode jsonBody;
    private final long elapsedMs;
    private final String correlationId;

    public ApiSnapshot(
            ParsedCurl request,
            int status,
            Map<String, String> responseHeaders,
            String rawBody,
            JsonNode jsonBody
    ) {
        this(request, status, responseHeaders, rawBody, jsonBody, 0L, "");
    }

    public ApiSnapshot(
            ParsedCurl request,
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

    public ParsedCurl request() {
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
}
