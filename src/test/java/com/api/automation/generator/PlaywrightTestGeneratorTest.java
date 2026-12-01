package com.api.automation.generator;

import com.api.automation.model.ApiSnapshot;
import com.api.automation.model.ParsedCurl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PlaywrightTestGeneratorTest {

    @Test
    void generatesContractAwareTestWithoutHardcodingSecrets() throws Exception {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Accept", "application/json");
        headers.put("Authorization", "Bearer super-secret");
        ParsedCurl request = new ParsedCurl(
                "GET",
                "https://jsonplaceholder.typicode.com/posts/1",
                headers,
                null,
                false
        );
        ApiSnapshot snapshot = new ApiSnapshot(
                request,
                200,
                Map.of("content-type", "application/json; charset=utf-8"),
                """
                {"userId":1,"id":1,"title":"hello","body":"world"}
                """,
                new ObjectMapper().readTree("""
                {"userId":1,"id":1,"title":"hello","body":"world"}
                """)
        );

        PlaywrightTestGenerator.GeneratedTest generated = new PlaywrightTestGenerator().generate(snapshot);

        assertThat(generated.className()).isEqualTo("GetPostsApiTest");
        assertThat(generated.relativePath()).isEqualTo("src/test/java/com/api/automation/tests/generated/GetPostsApiTest.java");
        assertThat(generated.schemaPath()).isEqualTo("src/test/resources/schemas/get-posts.json");
        assertThat(generated.source()).contains("package com.api.automation.tests.generated;");
        assertThat(generated.source()).contains("assertThat(exchange.status()).isEqualTo(200)");
        assertThat(generated.source()).contains("assertJsonSchema(exchange");
        assertThat(generated.source()).contains("secret(\"API_AUTHORIZATION\")");
        assertThat(generated.source()).doesNotContain("super-secret");
        assertThat(generated.source()).contains("json.get(\"title\").asText()).isNotBlank()");
        assertThat(generated.schemaJson()).contains("\"type\" : \"object\"");
    }

    @Test
    void preservesExactSingleLineBodyAndEscapesKeysAndHandlesNonJson() throws Exception {
        ParsedCurl post = new ParsedCurl(
                "POST",
                "https://api.example.test/posts",
                Map.of("Host", "api.example.test", "Content-Type", "application/json"),
                "{\"a\\\"b\":true,\"empty\":null,\"items\":[1,2]}",
                false
        );
        ApiSnapshot jsonSnapshot = new ApiSnapshot(
                post,
                201,
                Map.of("Content-Type", "application/json"),
                "{\"ok\":true,\"note\":null,\"a\\\"b\":1}",
                new ObjectMapper().readTree("{\"ok\":true,\"note\":null,\"a\\\"b\":1}")
        );

        PlaywrightTestGenerator.GeneratedTest postTest = new PlaywrightTestGenerator().generate(jsonSnapshot);
        assertThat(postTest.source()).doesNotContain(".header(\"Host\"");
        assertThat(postTest.source()).contains("assertThat(json.get(\"ok\").asBoolean()).isEqualTo(true)");
        assertThat(postTest.source()).contains("assertThat(json.get(\"note\").isNull()).isTrue()");
        assertThat(postTest.source()).contains("json.get(\"a\\\"b\")");
        assertThat(postTest.source()).doesNotContain("\"\"\"\n");

        ParsedCurl optionsRoot = new ParsedCurl("OPTIONS", "https://api.example.test/", Map.of(), null, false);
        ApiSnapshot textSnapshot = new ApiSnapshot(optionsRoot, 200, Map.of(), "ALLOW GET,POST", null);
        PlaywrightTestGenerator.GeneratedTest textTest = new PlaywrightTestGenerator().generate(textSnapshot);

        assertThat(textTest.schemaName()).isEqualTo("options-api.json");
        assertThat(textTest.schemaPath()).isNull();
        assertThat(textTest.source()).contains("@Feature(\"root\")");
        assertThat(textTest.source()).contains("assertThat(exchange.rawBody()).contains(\"ALLOW GET,POST\")");
    }
}
