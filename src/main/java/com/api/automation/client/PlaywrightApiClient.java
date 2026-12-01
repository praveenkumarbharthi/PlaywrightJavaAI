package com.api.automation.client;

import com.api.automation.auth.AuthStrategies;
import com.api.automation.auth.AuthStrategy;
import com.api.automation.config.TestConfig;
import com.api.automation.http.ApiTransport;
import com.api.automation.http.HttpExchange;
import com.api.automation.http.HttpRequestSpec;
import com.api.automation.http.TransportFactory;
import com.api.automation.model.ApiSnapshot;
import com.api.automation.model.ParsedCurl;

public final class PlaywrightApiClient implements AutoCloseable {
    private final ApiTransport client;
    private final TestConfig config;
    private final AuthStrategy auth;

    public PlaywrightApiClient() {
        this(TestConfig.load());
    }

    public PlaywrightApiClient(TestConfig config) {
        this(config, TransportFactory.create(config), AuthStrategies.fromConfig(config));
    }

    public PlaywrightApiClient(TestConfig config, ApiTransport transport, AuthStrategy auth) {
        this.config = config;
        this.client = transport;
        this.auth = auth == null ? AuthStrategy.none() : auth;
    }

    public ApiSnapshot execute(ParsedCurl request) {
        HttpRequestSpec spec = HttpRequestSpec.builder()
                .method(request.method())
                .url(request.url())
                .headers(request.headers())
                .body(request.body().orElse(null))
                .auth(auth)
                .build();
        HttpExchange exchange = client.execute(spec);
        return new ApiSnapshot(
                request,
                exchange.status(),
                exchange.responseHeaders(),
                exchange.rawBody(),
                exchange.jsonBody(),
                exchange.elapsedMs(),
                exchange.correlationId()
        );
    }

    public TestConfig config() {
        return config;
    }

    @Override
    public void close() {
        client.close();
    }
}
