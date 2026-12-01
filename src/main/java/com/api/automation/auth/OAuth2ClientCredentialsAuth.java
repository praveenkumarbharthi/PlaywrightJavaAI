package com.api.automation.auth;

import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class OAuth2ClientCredentialsAuth implements AuthStrategy {
    private static final long EXPIRY_SKEW_SECONDS = 30;
    private static final long DEFAULT_EXPIRES_IN_SECONDS = 3600;

    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private final String scope;
    private final TokenFetcher tokenFetcher;
    private final Supplier<Instant> clock;
    private final Object lock = new Object();

    private String cachedToken;
    private Instant expiresAt;

    public OAuth2ClientCredentialsAuth(String tokenUrl, String clientId, String clientSecret, String scope) {
        this(tokenUrl, clientId, clientSecret, scope, OAuth2ClientCredentialsAuth::fetchToken, Instant::now);
    }

    OAuth2ClientCredentialsAuth(
            String tokenUrl,
            String clientId,
            String clientSecret,
            String scope,
            TokenFetcher tokenFetcher,
            Supplier<Instant> clock
    ) {
        if (tokenUrl == null || tokenUrl.isBlank()) {
            throw new IllegalArgumentException("tokenUrl is required");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("clientId is required");
        }
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalArgumentException("clientSecret is required");
        }
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.scope = scope;
        this.tokenFetcher = tokenFetcher;
        this.clock = clock;
    }

    @Override
    public Map<String, String> headers() {
        return Map.of("Authorization", "Bearer " + token());
    }

    public String token() {
        synchronized (lock) {
            if (cachedToken == null || expired()) {
                Token token = tokenFetcher.fetch(this);
                cachedToken = token.value();
                expiresAt = clock.get().plusSeconds(Math.max(1, token.expiresInSeconds() - EXPIRY_SKEW_SECONDS));
            }
            return cachedToken;
        }
    }

    private boolean expired() {
        return expiresAt == null || !clock.get().isBefore(expiresAt);
    }

    Map<String, String> tokenRequestForm() {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "client_credentials");
        form.put("client_id", clientId);
        form.put("client_secret", clientSecret);
        if (scope != null && !scope.isBlank()) {
            form.put("scope", scope);
        }
        return form;
    }

    String tokenUrl() {
        return tokenUrl;
    }

    private static Token fetchToken(OAuth2ClientCredentialsAuth auth) {
        String payload = formEncode(auth.tokenRequestForm());
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(auth.tokenUrl()))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("Token endpoint returned HTTP " + response.statusCode());
            }
            JsonNode json = JsonSupport.mapper().readTree(response.body());
            JsonNode accessToken = json.get("access_token");
            if (accessToken == null || accessToken.asText().isBlank()) {
                throw new IllegalStateException("Token response is missing access_token");
            }
            long expiresIn = json.path("expires_in").asLong(DEFAULT_EXPIRES_IN_SECONDS);
            return new Token(accessToken.asText(), expiresIn);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Token request interrupted", interrupted);
        } catch (IOException ioError) {
            throw new IllegalStateException("Token request failed: " + ioError.getMessage(), ioError);
        }
    }

    private static String formEncode(Map<String, String> form) {
        StringBuilder out = new StringBuilder();
        form.forEach((key, value) -> {
            if (!out.isEmpty()) {
                out.append('&');
            }
            out.append(URLEncoder.encode(key, StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        });
        return out.toString();
    }

    @FunctionalInterface
    public interface TokenFetcher {
        Token fetch(OAuth2ClientCredentialsAuth auth);
    }

    public record Token(String value, long expiresInSeconds) {
    }
}
