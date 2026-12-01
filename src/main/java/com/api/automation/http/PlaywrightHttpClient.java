package com.api.automation.http;

import com.api.automation.config.TestConfig;
import com.api.automation.logging.HttpLogger;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class PlaywrightHttpClient implements ApiTransport {
    private final TestConfig config;
    private final HttpLogger logger;
    private final Playwright playwright;
    private final APIRequestContext context;

    public PlaywrightHttpClient(TestConfig config) {
        this.config = config;
        this.logger = new HttpLogger(config);
        this.playwright = Playwright.create(new Playwright.CreateOptions().setEnv(driverEnv()));
        this.context = playwright.request().newContext(new APIRequest.NewContextOptions()
                .setIgnoreHTTPSErrors(config.ignoreHttpsErrors())
                .setTimeout(config.timeoutMs()));
    }

    public APIRequestContext context() {
        return context;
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
            APIResponse response = dispatch(resolved);
            long elapsedMs = (System.nanoTime() - started) / 1_000_000;
            return HttpExchange.from(resolved, response, elapsedMs, correlationId);
        });
    }

    private APIResponse dispatch(HttpRequestSpec request) {
        RequestOptions options = RequestOptions.create();
        request.headers().forEach(options::setHeader);
        request.body().ifPresent(options::setData);
        return switch (request.method().toUpperCase(Locale.ROOT)) {
            case "GET" -> context.get(request.url(), options);
            case "POST" -> context.post(request.url(), options);
            case "PUT" -> context.put(request.url(), options);
            case "PATCH" -> context.patch(request.url(), options);
            case "DELETE" -> context.delete(request.url(), options);
            case "HEAD" -> context.head(request.url(), options);
            default -> context.fetch(request.url(), options.setMethod(request.method()));
        };
    }

    @Override
    public void close() {
        if (context != null) {
            context.dispose();
        }
        if (playwright != null) {
            playwright.close();
        }
    }

    private static Map<String, String> driverEnv() {
        Map<String, String> env = new HashMap<>(System.getenv());
        env.putIfAbsent("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1");
        env.putIfAbsent("PLAYWRIGHT_SKIP_VALIDATE_HOST_REQUIREMENTS", "1");
        return env;
    }
}
