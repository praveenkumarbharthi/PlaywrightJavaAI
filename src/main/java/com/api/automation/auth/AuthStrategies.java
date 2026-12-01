package com.api.automation.auth;

import com.api.automation.config.TestConfig;

import java.util.Locale;

public final class AuthStrategies {

    private AuthStrategies() {
    }

    public static AuthStrategy none() {
        return AuthStrategy.none();
    }

    public static AuthStrategy fromConfig(TestConfig config) {
        String type = config.optional("api.auth.type").orElse("none").toLowerCase(Locale.ROOT);
        return switch (type) {
            case "apikey", "api-key", "api_key" -> new ApiKeyAuth(
                    config.optional("api.auth.header").orElse("X-API-Key"),
                    config.secret(config.optional("api.auth.value.env").orElse("API_AUTH_VALUE")));
            case "bearer" -> new BearerTokenAuth(
                    config.secret(config.optional("api.auth.token.env").orElse("API_TOKEN")));
            case "basic" -> new BasicAuth(
                    config.optional("api.auth.username").orElseThrow(() -> new IllegalStateException(
                            "api.auth.username is required for basic auth")),
                    config.secret(config.optional("api.auth.password.env").orElse("API_PASSWORD")));
            case "oauth2", "oauth2-client-credentials", "client-credentials" -> new OAuth2ClientCredentialsAuth(
                    config.optional("api.auth.token.url").orElseThrow(() -> new IllegalStateException(
                            "api.auth.token.url is required for oauth2")),
                    config.secret(config.optional("api.auth.client.id.env").orElse("API_CLIENT_ID")),
                    config.secret(config.optional("api.auth.client.secret.env").orElse("API_CLIENT_SECRET")),
                    config.optional("api.auth.scope").orElse(null));
            case "none" -> AuthStrategy.none();
            default -> throw new IllegalArgumentException("Unknown api.auth.type: " + type);
        };
    }
}
