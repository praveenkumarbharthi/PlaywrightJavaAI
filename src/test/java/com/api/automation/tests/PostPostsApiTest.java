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
class PostPostsApiTest extends ApiTestBase {

    @Test
    @Tag("post")
    @Story("POST /posts")
    @DisplayName("POST /posts")
    void shouldPostPosts() {
        HttpExchange exchange = execute(HttpRequestSpec.builder()
                .method("POST")
                .url("https://jsonplaceholder.typicode.com/posts")
                .header("Content-Type", "application/json")
                .body("""
                {"title":"foo","body":"bar","userId":1}
                """)
                .build());

        assertThat(exchange.status()).isEqualTo(201);
        assertWithinSla(exchange);
        assertThat(exchange.responseHeaders().get("content-type")).isNotBlank();
        assertJsonSchema(exchange, "post-posts.json");

        JsonNode json = exchange.jsonBody();
        assertThat(json.isObject()).isTrue();
        assertThat(json.get("title").asText()).isEqualTo("foo");
        assertThat(json.get("body").asText()).isEqualTo("bar");
        assertThat(json.get("userId").asText()).isEqualTo("1");
        assertThat(json.get("id").asText()).isNotBlank();
    }
}
