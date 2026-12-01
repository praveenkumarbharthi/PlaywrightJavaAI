package com.api.automation.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("OAuth2 client credentials strategy")
class OAuth2ClientCredentialsAuthTest {

    private static final String TOKEN_URL = "https://auth.example.test/oauth2/token";

    @Test
    @DisplayName("requests a token once and reuses it until expiry")
    void cachesTokenUntilExpiry() {
        AtomicInteger fetches = new AtomicInteger();
        AtomicReference<Instant> clock = new AtomicReference<>(Instant.parse("2024-01-01T00:00:00Z"));
        OAuth2ClientCredentialsAuth auth = new OAuth2ClientCredentialsAuth(
                TOKEN_URL, "client-id", "client-secret", "read",
                source -> {
                    int attempt = fetches.incrementAndGet();
                    return new OAuth2ClientCredentialsAuth.Token("token-" + attempt, 3600);
                },
                clock::get);

        assertThat(auth.token()).isEqualTo("token-1");
        assertThat(auth.token()).isEqualTo("token-1");
        assertThat(fetches).hasValue(1);

        clock.set(clock.get().plusSeconds(3600));

        assertThat(auth.token()).isEqualTo("token-2");
        assertThat(fetches).hasValue(2);
    }

    @Test
    @DisplayName("exposes the token as a bearer Authorization header")
    void exposesBearerHeader() {
        OAuth2ClientCredentialsAuth auth = new OAuth2ClientCredentialsAuth(
                TOKEN_URL, "client-id", "client-secret", null,
                source -> new OAuth2ClientCredentialsAuth.Token("abc", 3600),
                Instant::now);

        assertThat(auth.headers()).containsExactlyEntriesOf(Map.of("Authorization", "Bearer abc"));
    }

    @Test
    @DisplayName("builds the client credentials grant form with scope")
    void buildsTokenRequestForm() {
        OAuth2ClientCredentialsAuth auth = new OAuth2ClientCredentialsAuth(
                TOKEN_URL, "client-id", "client-secret", "read write",
                source -> new OAuth2ClientCredentialsAuth.Token("abc", 3600),
                Instant::now);

        assertThat(auth.tokenUrl()).isEqualTo(TOKEN_URL);
        assertThat(auth.tokenRequestForm())
                .containsEntry("grant_type", "client_credentials")
                .containsEntry("client_id", "client-id")
                .containsEntry("client_secret", "client-secret")
                .containsEntry("scope", "read write");
    }

    @Test
    @DisplayName("omits the scope when none is configured")
    void omitsBlankScope() {
        OAuth2ClientCredentialsAuth auth = new OAuth2ClientCredentialsAuth(
                TOKEN_URL, "client-id", "client-secret", " ",
                source -> new OAuth2ClientCredentialsAuth.Token("abc", 3600),
                Instant::now);

        assertThat(auth.tokenRequestForm()).doesNotContainKey("scope");
    }

    @Test
    @DisplayName("rejects incomplete configuration")
    void rejectsIncompleteConfiguration() {
        assertThatThrownBy(() -> new OAuth2ClientCredentialsAuth(" ", "id", "secret", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OAuth2ClientCredentialsAuth(TOKEN_URL, " ", "secret", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OAuth2ClientCredentialsAuth(TOKEN_URL, "id", "", null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
