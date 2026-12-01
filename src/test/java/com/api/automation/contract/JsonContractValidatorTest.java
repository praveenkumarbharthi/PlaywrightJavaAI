package com.api.automation.contract;

import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JSON contract validator")
class JsonContractValidatorTest {

    private final JsonContractValidator validator = new JsonContractValidator();

    @Test
    @DisplayName("accepts a document that satisfies the schema")
    void acceptsValidDocument() throws Exception {
        JsonNode body = JsonSupport.mapper()
                .readTree("{\"userId\":1,\"id\":1,\"title\":\"t\",\"body\":\"b\"}");

        assertThat(validator.violations("get-posts.json", body)).isEmpty();
        validator.assertValid("get-posts.json", body);
    }

    @Test
    @DisplayName("reports missing required properties")
    void reportsMissingRequiredProperty() throws Exception {
        JsonNode body = JsonSupport.mapper().readTree("{\"userId\":1,\"id\":1,\"title\":\"t\"}");

        assertThat(validator.violations("get-posts.json", body))
                .isNotEmpty()
                .anySatisfy(message -> assertThat(message).contains("body"));
    }

    @Test
    @DisplayName("throws with a readable message on violation")
    void assertValidThrowsOnViolation() throws Exception {
        JsonNode body = JsonSupport.mapper().readTree("{}");

        assertThatThrownBy(() -> validator.assertValid("get-posts.json", body))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("get-posts.json");
    }

    @Test
    @DisplayName("fails fast when the schema resource is missing")
    void failsOnMissingSchema() throws Exception {
        JsonNode body = JsonSupport.mapper().readTree("{}");

        assertThatThrownBy(() -> validator.violations("does-not-exist.json", body))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does-not-exist.json");
    }
}
