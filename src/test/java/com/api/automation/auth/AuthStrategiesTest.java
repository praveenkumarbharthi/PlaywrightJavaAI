package com.api.automation.auth;

import com.api.automation.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("AuthStrategies factory")
class AuthStrategiesTest {

    @Test
    @DisplayName("returns none strategy by default")
    void returnsNoneByDefault() {
        TestConfig config = TestConfig.load("dev");
        assertThat(AuthStrategies.fromConfig(config).headers()).isEmpty();
        assertThat(AuthStrategies.none().headers()).isEmpty();
    }

    @Test
    @ResourceLock("system-properties")
    @DisplayName("builds bearer strategy from configured secret property")
    void buildsBearerFromConfig() {
        System.setProperty("CUSTOM_TOKEN", "my-bearer-token");
        try {
            TestConfig config = TestConfig.load("dev")
                    .withOverride("api.auth.type", "bearer")
                    .withOverride("api.auth.token.env", "CUSTOM_TOKEN");

            AuthStrategy strategy = AuthStrategies.fromConfig(config);
            assertThat(strategy).isInstanceOf(BearerTokenAuth.class);
            assertThat(strategy.headers()).containsEntry("Authorization", "Bearer my-bearer-token");
        } finally {
            System.clearProperty("CUSTOM_TOKEN");
        }
    }

    @Test
    @ResourceLock("system-properties")
    @DisplayName("builds api-key strategy from configured header and secret")
    void buildsApiKeyFromConfig() {
        System.setProperty("CUSTOM_API_KEY", "secret-key");
        try {
            TestConfig config = TestConfig.load("dev")
                    .withOverride("api.auth.type", "api-key")
                    .withOverride("api.auth.header", "X-Custom-Key")
                    .withOverride("api.auth.value.env", "CUSTOM_API_KEY");

            AuthStrategy strategy = AuthStrategies.fromConfig(config);
            assertThat(strategy).isInstanceOf(ApiKeyAuth.class);
            assertThat(strategy.headers()).containsEntry("X-Custom-Key", "secret-key");
        } finally {
            System.clearProperty("CUSTOM_API_KEY");
        }
    }

    @Test
    @ResourceLock("system-properties")
    @DisplayName("builds basic strategy from username and password secret")
    void buildsBasicFromConfig() {
        System.setProperty("CUSTOM_PWD", "s3cr3t");
        try {
            TestConfig config = TestConfig.load("dev")
                    .withOverride("api.auth.type", "basic")
                    .withOverride("api.auth.username", "alice")
                    .withOverride("api.auth.password.env", "CUSTOM_PWD");

            AuthStrategy strategy = AuthStrategies.fromConfig(config);
            assertThat(strategy).isInstanceOf(BasicAuth.class);
            assertThat(strategy.headers().get("Authorization")).startsWith("Basic ");
        } finally {
            System.clearProperty("CUSTOM_PWD");
        }
    }

    @Test
    @ResourceLock("system-properties")
    @DisplayName("builds oauth2 strategy from configured client credentials")
    void buildsOAuth2FromConfig() {
        System.setProperty("CUSTOM_CLIENT_ID", "cid");
        System.setProperty("CUSTOM_CLIENT_SECRET", "csec");
        try {
            TestConfig config = TestConfig.load("dev")
                    .withOverride("api.auth.type", "oauth2")
                    .withOverride("api.auth.token.url", "https://auth.example.test/token")
                    .withOverride("api.auth.client.id.env", "CUSTOM_CLIENT_ID")
                    .withOverride("api.auth.client.secret.env", "CUSTOM_CLIENT_SECRET")
                    .withOverride("api.auth.scope", "read");

            AuthStrategy strategy = AuthStrategies.fromConfig(config);
            assertThat(strategy).isInstanceOf(OAuth2ClientCredentialsAuth.class);
        } finally {
            System.clearProperty("CUSTOM_CLIENT_ID");
            System.clearProperty("CUSTOM_CLIENT_SECRET");
        }
    }

    @Test
    @DisplayName("fails fast on unknown auth type or missing required keys")
    void failsOnInvalidConfig() {
        TestConfig unknown = TestConfig.load("dev").withOverride("api.auth.type", "kerberos");
        assertThatThrownBy(() -> AuthStrategies.fromConfig(unknown))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("kerberos");

        TestConfig missingUser = TestConfig.load("dev").withOverride("api.auth.type", "basic");
        assertThatThrownBy(() -> AuthStrategies.fromConfig(missingUser))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("api.auth.username");

        TestConfig missingTokenUrl = TestConfig.load("dev").withOverride("api.auth.type", "oauth2");
        assertThatThrownBy(() -> AuthStrategies.fromConfig(missingTokenUrl))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("api.auth.token.url");
    }
}
