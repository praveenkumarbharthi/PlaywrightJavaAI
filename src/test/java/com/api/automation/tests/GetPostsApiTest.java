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
@Feature("posts")
class GetPostsApiTest extends ApiTestBase {

    @Test
    @Tag("get")
    @Story("GET /posts/1")
    @DisplayName("GET /posts/1")
    void shouldGetPosts1() {
        HttpExchange exchange = execute(HttpRequestSpec.builder()
                .method("GET")
                .url("https://jsonplaceholder.typicode.com/posts/1")
                .header("Accept", "application/json")
                .build());

        assertThat(exchange.status()).isEqualTo(200);
        assertWithinSla(exchange);
        assertThat(exchange.responseHeaders().get("content-type")).isNotBlank();
        assertJsonSchema(exchange, "get-posts.json");

        JsonNode json = exchange.jsonBody();
        assertThat(json.isObject()).isTrue();
        assertThat(json.get("userId").asText()).isEqualTo("1");
        assertThat(json.get("id").asText()).isNotBlank();
        assertThat(json.get("title").asText()).isNotBlank();
        assertThat(json.get("body").asText()).isNotBlank();
    }
}
