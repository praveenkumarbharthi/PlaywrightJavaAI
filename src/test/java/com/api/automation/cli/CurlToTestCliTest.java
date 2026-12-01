package com.api.automation.cli;

import com.api.automation.support.MockApiServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.nio.file.Files;
import java.nio.file.Path;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("mock")
@DisplayName("CurlToTestCli end-to-end generation")
class CurlToTestCliTest {

    private static MockApiServer server;

    @BeforeAll
    static void startServer() {
        server = new MockApiServer();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @BeforeEach
    void resetStubs() {
        server.reset();
    }

    @Test
    @ResourceLock("system-properties")
    @DisplayName("generates test and schema files from a curl file against live mock")
    void generatesFromCurlFile(@TempDir Path tempDir) throws Exception {
        server.wireMock().stubFor(get(urlEqualTo("/posts/1"))
                .willReturn(okJson("{\"userId\":1,\"id\":1,\"title\":\"cli\",\"body\":\"generated\"}")));

        Path curlFile = tempDir.resolve("latest.curl");
        Files.writeString(curlFile, "curl -X GET 'https://example.test/posts/1' -H 'Authorization: Bearer tok'");

        System.setProperty("api.base.url", server.baseUrl());
        System.setProperty("api.transport", "rest-assured");
        try {
            CurlToTestCli.run(new String[]{"--file", curlFile.toString()}, tempDir);
        } finally {
            System.clearProperty("api.base.url");
            System.clearProperty("api.transport");
        }

        Path testFile = tempDir.resolve("src/test/java/com/api/automation/tests/generated/GetPostsApiTest.java");
        Path schemaFile = tempDir.resolve("src/test/resources/schemas/get-posts.json");

        assertThat(testFile).exists();
        assertThat(schemaFile).exists();
        assertThat(Files.readString(testFile))
                .contains("secret(\"API_AUTHORIZATION\")")
                .doesNotContain("tok")
                .contains("assertJsonSchema(exchange, \"get-posts.json\")");
        assertThat(Files.readString(schemaFile)).contains("\"title\"");
    }

    @Test
    @ResourceLock("system-properties")
    @DisplayName("accepts inline --curl argument")
    void generatesFromInlineCurl(@TempDir Path tempDir) throws Exception {
        server.wireMock().stubFor(get(urlEqualTo("/health"))
                .willReturn(okJson("{\"status\":\"UP\"}")));

        System.setProperty("api.base.url", server.baseUrl());
        System.setProperty("api.transport", "rest-assured");
        try {
            CurlToTestCli.run(new String[]{"--curl", "curl https://example.test/health"}, tempDir);
        } finally {
            System.clearProperty("api.base.url");
            System.clearProperty("api.transport");
        }

        assertThat(tempDir.resolve("src/test/java/com/api/automation/tests/generated/GetHealthApiTest.java")).exists();
    }
}
