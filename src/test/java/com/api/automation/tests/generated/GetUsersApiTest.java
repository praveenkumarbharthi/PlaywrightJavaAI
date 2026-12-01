package com.api.automation.tests.generated;

import com.api.automation.http.HttpExchange;
import com.api.automation.http.HttpRequestSpec;
import com.api.automation.support.ApiTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("generated")
@Tag("smoke")
@Epic("API contracts")
@Feature("users")
class GetUsersApiTest extends ApiTestBase {

    @Test
    @Tag("get")
    @Story("GET /users")
    @DisplayName("GET /users")
    void shouldGetUsers() {
        HttpRequestSpec.Builder request = HttpRequestSpec.builder()
                .method("GET")
                .url("https://fake-json-api.mock.beeceptor.com/users");

        HttpExchange exchange = execute(request.build());

        assertThat(exchange.status()).isEqualTo(200);
        assertWithinSla(exchange);
        assertThat(exchange.responseHeaders().get("content-type")).isNotBlank();
        assertJsonSchema(exchange, "get-users.json");
        JsonNode json = exchange.jsonBody();
        assertThat(json).isNotNull();
        assertThat(json.isArray()).isTrue();
        assertThat(json.size()).isGreaterThan(0);
        assertThat(json.get(0).isObject()).isTrue();
        assertThat(json.get(0).get("id").asText()).isNotBlank();
        assertThat(json.get(0).get("name").asText()).isNotBlank();
        assertThat(json.get(0).get("company").asText()).isNotBlank();
        assertThat(json.get(0).get("username").asText()).isNotBlank();
        assertThat(json.get(0).get("email").asText()).isNotBlank();
        assertThat(json.get(0).get("address").asText()).isNotBlank();
    }
}
