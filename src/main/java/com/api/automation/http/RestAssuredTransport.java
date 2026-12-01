package com.api.automation.http;

import com.api.automation.config.TestConfig;
import com.api.automation.logging.HttpLogger;
import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RedirectConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class RestAssuredTransport implements ApiTransport {
    private final TestConfig config;
    private final HttpLogger logger;

    public RestAssuredTransport(TestConfig config) {
        this.config = config;
        this.logger = new HttpLogger(config);
    }

    @Override
    public HttpExchange execute(HttpRequestSpec request) {
        String url = config.resolveUrl(request.url());
        HttpRequestSpec resolved = new HttpRequestSpec(request.method(), url,
                request.effectiveHeaders(), request.body().orElse(null), request.auth());
        String correlationId = logger.start(resolved.method(), resolved.url(),
                resolved.headers(), resolved.body().orElse(null));
        return new RetryExecutor(config, logger).run(resolved, correlationId, () -> {
            long started = System.nanoTime();
            Response response = dispatch(resolved);
            long elapsedMs = (System.nanoTime() - started) / 1_000_000;
            return HttpExchange.of(resolved, response.statusCode(), responseHeaders(response),
                    response.asString(), elapsedMs, correlationId);
        });
    }

    private Response dispatch(HttpRequestSpec request) {
        RequestSpecification spec = RestAssured.given()
                .config(RestAssuredConfig.config()
                        .httpClient(HttpClientConfig.httpClientConfig()
                                .setParam("http.connection.timeout", config.timeoutMs())
                                .setParam("http.socket.timeout", config.timeoutMs()))
                        .redirect(RedirectConfig.redirectConfig().followRedirects(true)))
                .headers(request.headers());
        if (config.ignoreHttpsErrors()) {
            spec = spec.relaxedHTTPSValidation();
        }
        String body = request.body().orElse(null);
        if (body != null) {
            spec = spec.body(body);
        }
        return switch (request.method().toUpperCase(Locale.ROOT)) {
            case "GET" -> spec.get(request.url());
            case "POST" -> spec.post(request.url());
            case "PUT" -> spec.put(request.url());
            case "PATCH" -> spec.patch(request.url());
            case "DELETE" -> spec.delete(request.url());
            case "HEAD" -> spec.head(request.url());
            case "OPTIONS" -> spec.options(request.url());
            default -> spec.request(request.method(), request.url());
        };
    }

    private static Map<String, String> responseHeaders(Response response) {
        Map<String, String> headers = new LinkedHashMap<>();
        response.headers().forEach(header -> headers.put(header.getName().toLowerCase(Locale.ROOT), header.getValue()));
        return headers;
    }

    @Override
    public void close() {
        // RestAssured holds no persistent resources that require explicit disposal.
    }
}
