package com.api.automation.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Auth strategies")
class AuthStrategyTest {

    @Test
    @DisplayName("api key strategy emits the configured header")
    void apiKeyEmitsHeader() {
        AuthStrategy strategy = new ApiKeyAuth("X-API-Key", "abc123");

        assertThat(strategy.headers()).containsExactlyEntriesOf(Map.of("X-API-Key", "abc123"));
    }

    @Test
    @DisplayName("bearer strategy emits an Authorization header")
    void bearerEmitsAuthorization() {
        AuthStrategy strategy = new BearerTokenAuth("token-value");

        assertThat(strategy.headers()).containsExactlyEntriesOf(Map.of("Authorization", "Bearer token-value"));
    }

    @Test
    @DisplayName("basic strategy base64 encodes credentials")
    void basicEncodesCredentials() {
        AuthStrategy strategy = new BasicAuth("user", "p@ss");
        String expected = "Basic " + Base64.getEncoder()
                .encodeToString("user:p@ss".getBytes(StandardCharsets.UTF_8));

        assertThat(strategy.headers()).containsExactlyEntriesOf(Map.of("Authorization", expected));
    }

    @Test
    @DisplayName("none strategy adds no headers")
    void noneAddsNoHeaders() {
        assertThat(AuthStrategy.none().headers()).isEmpty();
    }

    @Test
    @DisplayName("strategies expose a readable name")
    void exposesName() {
        assertThat(new ApiKeyAuth("X-API-Key", "abc").name()).isEqualTo("ApiKeyAuth");
    }

    @Test
    @DisplayName("blank configuration is rejected")
    void rejectsBlankConfiguration() {
        assertThatThrownBy(() -> new ApiKeyAuth(" ", "key")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApiKeyAuth("X-API-Key", " ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BearerTokenAuth(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BasicAuth(" ", "pwd")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BasicAuth("user", null)).isInstanceOf(IllegalArgumentException.class);
    }
}
