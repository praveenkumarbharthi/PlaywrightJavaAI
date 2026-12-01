package com.api.automation.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestConfigTest {

    @Test
    void loadsDevDefaults() {
        TestConfig config = TestConfig.load("dev");

        assertThat(config.env()).isEqualTo("dev");
        assertThat(config.environment()).isEqualTo(Environment.DEV);
        assertThat(config.timeoutMs()).isEqualTo(30_000);
        assertThat(config.retryCount()).isEqualTo(2);
        assertThat(config.retryBackoffMs()).isEqualTo(250L);
        assertThat(config.slaMs()).isEqualTo(8_000);
    }

    @Test
    void loadsCanonicalEnvOverlayForAliases() {
        TestConfig config = TestConfig.load("stage");

        assertThat(config.environment()).isEqualTo(Environment.STAGING);
        assertThat(config.timeoutMs()).isEqualTo(20_000);
        assertThat(config.slaMs()).isEqualTo(5_000);
    }

    @Test
    @ResourceLock("system-properties")
    void resolvesSecretsAndFailsOnMissingRequiredSecret() {
        System.setProperty("TEST_API_SECRET", "  top-secret  ");
        try {
            TestConfig config = TestConfig.load("dev");
            assertThat(config.secret("TEST_API_SECRET")).isEqualTo("top-secret");
            assertThat(config.optionalSecret("TEST_API_SECRET")).contains("top-secret");
            assertThat(config.optionalSecret(" ")).isEmpty();
            assertThatThrownBy(() -> config.secret("MISSING_TEST_SECRET"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("MISSING_TEST_SECRET");
        } finally {
            System.clearProperty("TEST_API_SECRET");
        }
    }

    @Test
    @ResourceLock("system-properties")
    void resolvesRelativePathsWithoutLeadingSlashAndBasePaths() {
        TestConfig config = TestConfig.load("dev")
                .withOverride("api.base.url", "https://staging.example.test/api/v1/");

        assertThat(config.resolveUrl("users/1")).isEqualTo("https://staging.example.test/api/v1/users/1");
        assertThat(config.resolveUrl("https://prod.example.test/users/1?active=true"))
                .isEqualTo("https://staging.example.test/api/v1/users/1?active=true");
        assertThat(config.withOverride("api.base.url", null).baseUrl()).isEmpty();
    }

    @Test
    @ResourceLock("system-properties")
    void resolvesRelativePathsAgainstBaseUrl() {
        System.setProperty("api.base.url", "https://api.example.test");
        try {
            TestConfig config = TestConfig.load("dev");
            assertThat(config.resolveUrl("/users/1")).isEqualTo("https://api.example.test/users/1");
        } finally {
            System.clearProperty("api.base.url");
        }
    }

    @Test
    @ResourceLock("system-properties")
    void rewritesHostWhenBaseUrlIsSet() {
        System.setProperty("api.base.url", "https://staging.example.test");
        try {
            TestConfig config = TestConfig.load("dev");
            assertThat(config.resolveUrl("https://prod.example.test/users/1?active=true"))
                    .isEqualTo("https://staging.example.test/users/1?active=true");
        } finally {
            System.clearProperty("api.base.url");
        }
    }
}
