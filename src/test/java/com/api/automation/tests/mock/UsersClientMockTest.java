package com.api.automation.tests.mock;

import com.api.automation.auth.AuthStrategy;
import com.api.automation.client.ApiResponse;
import com.api.automation.client.UsersClient;
import com.api.automation.config.TestConfig;
import com.api.automation.http.TransportFactory;
import com.api.automation.http.TransportType;
import com.api.automation.model.User;
import com.api.automation.support.MockApiServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("mock")
@DisplayName("Typed UsersClient over a stubbed API")
class UsersClientMockTest {

    private static final String USER_JSON = """
            {"id":1,"name":"Leanne Graham","username":"Bret","email":"Sincere@april.biz",
             "address":{"street":"Kulas Light","suite":"Apt. 556","city":"Gwenborough","zipcode":"92998-3874",
                        "geo":{"lat":"-37.3159","lng":"81.1496"}},
             "phone":"1-770-736-8031","website":"hildegard.org",
             "company":{"name":"Romaguera-Crona","catchPhrase":"Multi-layered","bs":"harness"}}
            """;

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

    @ParameterizedTest(name = "{0} lists users as typed models")
    @EnumSource(TransportType.class)
    void listsUsers(TransportType transport) {
        server.wireMock().stubFor(get(urlEqualTo("/users")).willReturn(okJson("[" + USER_JSON + "]")));

        try (UsersClient client = client(transport)) {
            ApiResponse<List<User>> response = client.list();
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.requireSuccess())
                    .hasSize(1)
                    .first()
                    .extracting(User::username)
                    .isEqualTo("Bret");
        }
    }

    @ParameterizedTest(name = "{0} maps nested address and company objects")
    @EnumSource(TransportType.class)
    void mapsNestedObjects(TransportType transport) {
        server.wireMock().stubFor(get(urlEqualTo("/users/1")).willReturn(okJson(USER_JSON)));

        try (UsersClient client = client(transport)) {
            ApiResponse<User> response = client.byId(1);
            User user = response.requireSuccess();

            assertThat(user.email()).isEqualTo("Sincere@april.biz");
            assertThat(user.address().city()).isEqualTo("Gwenborough");
            assertThat(user.address().geo().lat()).isEqualTo("-37.3159");
            assertThat(user.company().name()).isEqualTo("Romaguera-Crona");
        }
    }

    private static UsersClient client(TransportType transport) {
        TestConfig config = TestConfig.load()
                .withOverride("api.base.url", server.baseUrl())
                .withOverride("api.transport", transport.name());
        return new UsersClient(config, TransportFactory.create(config), AuthStrategy.none());
    }
}
