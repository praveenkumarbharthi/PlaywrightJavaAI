package com.api.automation.client;

import com.api.automation.auth.AuthStrategy;
import com.api.automation.config.TestConfig;
import com.api.automation.http.TransportFactory;
import com.api.automation.http.TransportType;
import com.api.automation.model.Post;
import com.api.automation.support.MockApiServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("mock")
@DisplayName("BaseApiClient HTTP verbs and retry guards")
class BaseApiClientMockTest {

    private static final String POST_JSON = "{\"userId\":1,\"id\":1,\"title\":\"updated\",\"body\":\"body\"}";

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

    @ParameterizedTest(name = "{0} supports query params, put, patch, and delete")
    @EnumSource(TransportType.class)
    void supportsAllCrudVerbsAndQueryParams(TransportType transport) {
        server.wireMock().stubFor(get(urlEqualTo("/posts?userId=1")).willReturn(okJson(POST_JSON)));
        server.wireMock().stubFor(put(urlEqualTo("/posts/1")).willReturn(okJson(POST_JSON)));
        server.wireMock().stubFor(patch(urlEqualTo("/posts/1")).willReturn(okJson(POST_JSON)));
        server.wireMock().stubFor(delete(urlEqualTo("/posts/1")).willReturn(aResponse().withStatus(204)));

        TestConfig config = TestConfig.load("dev")
                .withOverride("api.base.url", server.baseUrl())
                .withOverride("api.transport", transport.name());

        try (StubClient client = new StubClient(config)) {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("userId", "1");
            query.put("ignored", null);

            assertThat(client.queryPost("/posts", query).body().title()).isEqualTo("updated");
            assertThat(client.replacePost("/posts/1", Post.of(1, "updated", "body")).status()).isEqualTo(200);
            assertThat(client.patchPost("/posts/1", Map.of("title", "updated")).status()).isEqualTo(200);
            ApiResponse<Void> deleted = client.deletePost("/posts/1");
            assertThat(deleted.status()).isEqualTo(204);
            assertThat(deleted.body()).isNull();
        }
    }

    @ParameterizedTest(name = "{0} never retries POST on 503 and retries GET on timeout")
    @EnumSource(TransportType.class)
    void enforcesRetryIdempotencyAndRecoversFromTimeout(TransportType transport) {
        server.wireMock().stubFor(post(urlEqualTo("/posts")).willReturn(aResponse().withStatus(503)));

        String scenario = "timeout-recover";
        server.wireMock().stubFor(get(urlEqualTo("/posts/1"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withFixedDelay(600).withStatus(200).withBody(POST_JSON))
                .willSetStateTo("ok"));
        server.wireMock().stubFor(get(urlEqualTo("/posts/1"))
                .inScenario(scenario)
                .whenScenarioStateIs("ok")
                .willReturn(okJson(POST_JSON)));

        TestConfig config = TestConfig.load("dev")
                .withOverride("api.base.url", server.baseUrl())
                .withOverride("api.transport", transport.name())
                .withOverride("api.timeout.ms", "200")
                .withOverride("api.retry.count", "1")
                .withOverride("api.retry.backoff.ms", "20");

        try (StubClient client = new StubClient(config)) {
            ApiResponse<Post> postResp = client.createPost("/posts", Post.of(1, "t", "b"));
            assertThat(postResp.status()).isEqualTo(503);
            server.wireMock().verify(1, postRequestedFor(urlEqualTo("/posts")));

            ApiResponse<Post> getResp = client.getPost("/posts/1");
            assertThat(getResp.status()).isEqualTo(200);
            server.wireMock().verify(2, getRequestedFor(urlEqualTo("/posts/1")));
        }
    }

    private static final class StubClient extends BaseApiClient {
        private StubClient(TestConfig config) {
            super(config, TransportFactory.create(config), AuthStrategy.none());
        }

        private ApiResponse<Post> queryPost(String path, Map<String, String> query) {
            return get(path, query, Post.class);
        }

        private ApiResponse<Post> getPost(String path) {
            return get(path, Post.class);
        }

        private ApiResponse<Post> createPost(String path, Post post) {
            return post(path, post, Post.class);
        }

        private ApiResponse<Post> replacePost(String path, Post post) {
            return put(path, post, Post.class);
        }

        private ApiResponse<Post> patchPost(String path, Object patch) {
            return patch(path, patch, Post.class);
        }

        private ApiResponse<Void> deletePost(String path) {
            return delete(path);
        }
    }
}
