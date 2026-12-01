package com.api.automation.tests.mock;

import com.api.automation.auth.ApiKeyAuth;
import com.api.automation.auth.AuthStrategy;
import com.api.automation.client.ApiResponse;
import com.api.automation.client.PostsClient;
import com.api.automation.config.TestConfig;
import com.api.automation.contract.JsonContractValidator;
import com.api.automation.http.TransportFactory;
import com.api.automation.http.TransportType;
import com.api.automation.model.Post;
import com.api.automation.support.AllureSupport;
import com.api.automation.support.MockApiServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("mock")
@DisplayName("Typed PostsClient over a stubbed API")
class PostsClientMockTest {

    private static final String POST_JSON = "{\"userId\":1,\"id\":1,\"title\":\"hello\",\"body\":\"world\"}";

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

    @ParameterizedTest(name = "{0} lists posts as typed models")
    @EnumSource(TransportType.class)
    void listsPosts(TransportType transport) {
        server.wireMock().stubFor(get(urlEqualTo("/posts")).willReturn(okJson("[" + POST_JSON + "]")));

        try (PostsClient client = client(transport, AuthStrategy.none())) {
            ApiResponse<List<Post>> response = client.list();
            AllureSupport.attach(response);
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.requireSuccess())
                    .hasSize(1)
                    .first()
                    .extracting(Post::title)
                    .isEqualTo("hello");
        }
    }

    @ParameterizedTest(name = "{0} returns a typed model for a single resource")
    @EnumSource(TransportType.class)
    void returnsTypedModel(TransportType transport) {
        server.wireMock().stubFor(get(urlEqualTo("/posts/1")).willReturn(okJson(POST_JSON)));

        try (PostsClient client = client(transport, AuthStrategy.none())) {
            ApiResponse<Post> response = client.byId(1);
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.body().id()).isEqualTo(1L);
            assertThat(response.body().title()).isEqualTo("hello");
            assertThat(new JsonContractValidator().violations("get-posts.json", response.json())).isEmpty();
        }
    }

    @ParameterizedTest(name = "{0} retries transient failures on idempotent requests")
    @EnumSource(TransportType.class)
    void retriesTransientFailures(TransportType transport) {
        String scenario = "recover";
        server.wireMock().stubFor(get(urlEqualTo("/posts/1"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("ok"));
        server.wireMock().stubFor(get(urlEqualTo("/posts/1"))
                .inScenario(scenario)
                .whenScenarioStateIs("ok")
                .willReturn(okJson(POST_JSON)));

        try (PostsClient client = client(transport, AuthStrategy.none())) {
            ApiResponse<Post> response = client.byId(1);
            assertThat(response.status()).isEqualTo(200);
        }
        server.wireMock().verify(2, getRequestedFor(urlEqualTo("/posts/1")));
    }

    @ParameterizedTest(name = "{0} applies the configured auth strategy")
    @EnumSource(TransportType.class)
    void appliesAuthStrategy(TransportType transport) {
        server.wireMock().stubFor(post(urlEqualTo("/posts"))
                .withHeader("X-Api-Key", equalTo("s3cr3t"))
                .willReturn(aResponse().withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody(POST_JSON)));

        try (PostsClient client = client(transport, new ApiKeyAuth("X-Api-Key", "s3cr3t"))) {
            ApiResponse<Post> response = client.create(Post.of(1, "hello", "world"));
            AllureSupport.attach(response);
            assertThat(response.status()).isEqualTo(201);
        }
        server.wireMock().verify(postRequestedFor(urlEqualTo("/posts"))
                .withHeader("X-Api-Key", equalTo("s3cr3t")));
    }

    private static PostsClient client(TransportType transport, AuthStrategy auth) {
        TestConfig config = TestConfig.load()
                .withOverride("api.base.url", server.baseUrl())
                .withOverride("api.transport", transport.name());
        return new PostsClient(config, TransportFactory.create(config), auth);
    }
}
