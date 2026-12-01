package com.api.automation.client;

import com.api.automation.auth.AuthStrategy;
import com.api.automation.config.TestConfig;
import com.api.automation.http.ApiTransport;
import com.api.automation.http.HttpExchange;
import com.api.automation.http.HttpRequestSpec;
import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.type.TypeFactory;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public abstract class BaseApiClient implements AutoCloseable {
    private static final TypeFactory TYPES = TypeFactory.defaultInstance();

    protected final TestConfig config;
    protected final ApiTransport transport;
    protected final AuthStrategy auth;

    protected BaseApiClient(TestConfig config, ApiTransport transport, AuthStrategy auth) {
        this.config = config;
        this.transport = transport;
        this.auth = auth == null ? AuthStrategy.none() : auth;
        if (config.baseUrl().isEmpty()) {
            throw new IllegalStateException("api.base.url is required for typed clients. Set API_BASE_URL or "
                    + "api.base.url in config/" + config.env() + ".properties");
        }
    }

    protected <T> ApiResponse<T> get(String path, Class<T> type) {
        return execute(request("GET", path, Map.of()).build(), TYPES.constructType(type));
    }

    protected <T> ApiResponse<T> get(String path, Map<String, String> query, Class<T> type) {
        return execute(request("GET", path, query).build(), TYPES.constructType(type));
    }

    protected <E> ApiResponse<List<E>> getList(String path, Class<E> elementType) {
        return getList(path, Map.of(), elementType);
    }

    protected <E> ApiResponse<List<E>> getList(String path, Map<String, String> query, Class<E> elementType) {
        return execute(request("GET", path, query).build(),
                TYPES.constructCollectionType(List.class, elementType));
    }

    protected <T> ApiResponse<T> post(String path, Object payload, Class<T> type) {
        return execute(request("POST", path, Map.of()).header("Content-Type", "application/json")
                .body(serialize(payload)).build(), TYPES.constructType(type));
    }

    protected <T> ApiResponse<T> put(String path, Object payload, Class<T> type) {
        return execute(request("PUT", path, Map.of()).header("Content-Type", "application/json")
                .body(serialize(payload)).build(), TYPES.constructType(type));
    }

    protected <T> ApiResponse<T> patch(String path, Object payload, Class<T> type) {
        return execute(request("PATCH", path, Map.of()).header("Content-Type", "application/json")
                .body(serialize(payload)).build(), TYPES.constructType(type));
    }

    protected ApiResponse<Void> delete(String path) {
        return execute(request("DELETE", path, Map.of()).build(), null);
    }

    protected HttpRequestSpec.Builder request(String method, String path, Map<String, String> query) {
        return HttpRequestSpec.builder()
                .method(method)
                .url(withQuery(path, query))
                .auth(auth)
                .header("Accept", "application/json");
    }

    protected <T> ApiResponse<T> execute(HttpRequestSpec spec, JavaType type) {
        HttpExchange exchange = transport.execute(spec);
        return new ApiResponse<>(exchange, deserialize(exchange, type));
    }

    public void close() {
        transport.close();
    }

    private static <T> T deserialize(HttpExchange exchange, JavaType type) {
        if (type == null) {
            return null;
        }
        String body = exchange.rawBody();
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return JsonSupport.mapper().readValue(body, type);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to deserialize response body for HTTP "
                    + exchange.status(), e);
        }
    }

    private static String serialize(Object payload) {
        if (payload == null || payload instanceof String) {
            return (String) payload;
        }
        try {
            return JsonSupport.mapper().writeValueAsString(payload);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to serialize request payload", e);
        }
    }

    private static String withQuery(String path, Map<String, String> query) {
        if (query == null || query.isEmpty()) {
            return path;
        }
        StringBuilder builder = new StringBuilder(path);
        boolean first = true;
        for (Map.Entry<String, String> entry : query.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            builder.append(first ? (path.contains("?") ? '&' : '?') : '&');
            first = false;
            builder.append(encode(entry.getKey())).append('=').append(encode(entry.getValue()));
        }
        return builder.toString();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
