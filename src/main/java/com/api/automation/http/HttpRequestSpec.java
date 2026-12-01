package com.api.automation.http;

import com.api.automation.auth.AuthStrategy;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class HttpRequestSpec {
    private final String method;
    private final String url;
    private final Map<String, String> headers;
    private final String body;
    private final AuthStrategy auth;

    public HttpRequestSpec(String method, String url, Map<String, String> headers, String body) {
        this(method, url, headers, body, AuthStrategy.none());
    }

    public HttpRequestSpec(String method, String url, Map<String, String> headers, String body, AuthStrategy auth) {
        this.method = method;
        this.url = url;
        this.headers = headers == null ? Map.of() : Map.copyOf(headers);
        this.body = body;
        this.auth = auth == null ? AuthStrategy.none() : auth;
    }

    public String method() {
        return method;
    }

    public String url() {
        return url;
    }

    public Map<String, String> headers() {
        return headers;
    }

    public Optional<String> body() {
        return Optional.ofNullable(body);
    }

    public AuthStrategy auth() {
        return auth;
    }

    public Map<String, String> effectiveHeaders() {
        Map<String, String> merged = new LinkedHashMap<>(auth.headers());
        merged.putAll(headers);
        return Map.copyOf(merged);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String method = "GET";
        private String url;
        private final Map<String, String> headers = new LinkedHashMap<>();
        private String body;
        private AuthStrategy auth = AuthStrategy.none();

        public Builder method(String method) {
            this.method = method;
            return this;
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder header(String name, String value) {
            this.headers.put(name, value);
            return this;
        }

        public Builder headers(Map<String, String> headers) {
            if (headers != null) {
                this.headers.putAll(headers);
            }
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public Builder auth(AuthStrategy auth) {
            this.auth = auth == null ? AuthStrategy.none() : auth;
            return this;
        }

        public HttpRequestSpec build() {
            return new HttpRequestSpec(method, url, headers, body, auth);
        }
    }
}
