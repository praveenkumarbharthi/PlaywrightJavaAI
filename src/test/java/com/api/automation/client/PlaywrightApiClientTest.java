package com.api.automation.client;

import com.api.automation.config.TestConfig;
import com.api.automation.http.TransportType;
import com.api.automation.model.ApiSnapshot;
import com.api.automation.model.ParsedCurl;
import com.api.automation.support.MockApiServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("mock")
@DisplayName("PlaywrightApiClient transport selection")
class PlaywrightApiClientTest {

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

    @ParameterizedTest(name = "{0} executes parsed curl via configured transport")
    @EnumSource(TransportType.class)
    void executesParsedCurlViaConfiguredTransport(TransportType transport) {
        server.wireMock().stubFor(get(urlEqualTo("/posts/1"))
                .withHeader("Accept", equalTo("application/json"))
                .willReturn(okJson("{\"id\":1,\"title\":\"hello\"}")));

        TestConfig config = TestConfig.load("dev")
                .withOverride("api.base.url", server.baseUrl())
                .withOverride("api.transport", transport.name());

        ParsedCurl parsed = new ParsedCurl(
                "GET",
                "https://api.example.test/posts/1",
                Map.of("Accept", "application/json"),
                null,
                false
        );

        try (PlaywrightApiClient client = new PlaywrightApiClient(config)) {
            ApiSnapshot snapshot = client.execute(parsed);
            assertThat(client.config()).isSameAs(config);
            assertThat(snapshot.status()).isEqualTo(200);
            assertThat(snapshot.json()).isTrue();
            assertThat(snapshot.jsonBody().get("title").asText()).isEqualTo("hello");
            assertThat(snapshot.correlationId()).isNotBlank();
            assertThat(snapshot.responseHeaders()).containsKey("content-type");
        }
    }
}
