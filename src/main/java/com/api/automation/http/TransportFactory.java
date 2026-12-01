package com.api.automation.http;

import com.api.automation.config.TestConfig;

public final class TransportFactory {

    private TransportFactory() {
    }

    public static ApiTransport create(TestConfig config) {
        return switch (TransportType.from(config.optional("api.transport").orElse("playwright"))) {
            case REST_ASSURED -> new RestAssuredTransport(config);
            case PLAYWRIGHT -> new PlaywrightHttpClient(config);
        };
    }
}
