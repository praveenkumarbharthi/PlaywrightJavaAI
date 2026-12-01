package com.api.automation.security;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecretMaskerTest {

    @Test
    void masksAuthorizationAndTokens() {
        Map<String, String> masked = SecretMasker.headers(Map.of(
                "Authorization", "Bearer abc.def",
                "Accept", "application/json"
        ));

        assertThat(masked.get("Authorization")).isEqualTo("***");
        assertThat(masked.get("Accept")).isEqualTo("application/json");
        assertThat(SecretMasker.body("{\"token\":\"live-secret\",\"name\":\"Ada\"}"))
                .contains("\"token\":\"***\"")
                .contains("\"name\":\"Ada\"");
        assertThat(SecretMasker.body("{\"client_secret\":\"cs123\"} Authorization: Basic dXNlcjpwYXNz"))
                .contains("\"client_secret\":\"***\"")
                .contains("Basic ***")
                .doesNotContain("cs123")
                .doesNotContain("dXNlcjpwYXNz");
    }

    @Test
    void masksSensitiveQueryParamsAndTruncatesSafely() {
        assertThat(SecretMasker.url("https://api.example.test/items?page=2&api_key=k123&token=t456"))
                .isEqualTo("https://api.example.test/items?page=2&api_key=***&token=***");
        assertThat(SecretMasker.truncate("abcdef", 3)).isEqualTo("abc...(truncated)");
        assertThat(SecretMasker.truncate("abc", 10)).isEqualTo("abc");
    }
}
