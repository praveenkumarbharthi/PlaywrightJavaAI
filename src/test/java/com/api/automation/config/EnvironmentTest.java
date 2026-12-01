package com.api.automation.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Environment resolution")
class EnvironmentTest {

    @Test
    @DisplayName("maps aliases to canonical environments")
    void mapsAliases() {
        assertThat(Environment.from("stage")).isEqualTo(Environment.STAGING);
        assertThat(Environment.from("STG")).isEqualTo(Environment.STAGING);
        assertThat(Environment.from("production")).isEqualTo(Environment.PROD);
        assertThat(Environment.from("PRD")).isEqualTo(Environment.PROD);
        assertThat(Environment.from("dev")).isEqualTo(Environment.DEV);
    }

    @Test
    @DisplayName("defaults to dev for unknown or blank input")
    void defaultsToDev() {
        assertThat(Environment.from(null)).isEqualTo(Environment.DEV);
        assertThat(Environment.from("  ")).isEqualTo(Environment.DEV);
        assertThat(Environment.from("qa")).isEqualTo(Environment.DEV);
    }

    @Test
    @DisplayName("exposes the canonical id")
    void exposesId() {
        assertThat(Environment.STAGING.id()).isEqualTo("staging");
        assertThat(Environment.PROD.id()).isEqualTo("prod");
    }
}
