package com.api.automation.tests;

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

@Tag("smoke")
@Epic("API contracts")
@Feature("users")
class GetUsersApiTest extends ApiTestBase {

    @Test
    @Tag("get")
    @Story("GET /users")
    @DisplayName("GET /users")
    void shouldGetUsers() {
        HttpExchange exchange = execute(HttpRequestSpec.builder()
                .method("GET")
                .url("https://fake-json-api.mock.beeceptor.com/users")
                .build());

        assertThat(exchange.status()).isEqualTo(200);
        assertWithinSla(exchange);
        assertThat(exchange.responseHeaders().get("content-type")).isNotBlank();
        assertJsonSchema(exchange, "get-users.json");

        JsonNode json = exchange.jsonBody();
        assertThat(json.isArray()).isTrue();
        assertThat(json.size()).isGreaterThan(0);
        JsonNode firstUser = json.get(0);
        assertThat(firstUser.isObject()).isTrue();
        assertThat(firstUser.get("id").asText()).isNotBlank();
        assertThat(firstUser.get("name").asText()).isNotBlank();
        assertThat(firstUser.get("company").asText()).isNotBlank();
        assertThat(firstUser.get("username").asText()).isNotBlank();
        assertThat(firstUser.get("email").asText()).isNotBlank();
        assertThat(firstUser.get("address").asText()).isNotBlank();
    }
}
