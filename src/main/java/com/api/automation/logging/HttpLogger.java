package com.api.automation.logging;

import com.api.automation.config.TestConfig;
import com.api.automation.security.SecretMasker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;

public final class HttpLogger {
    private static final Logger LOG = LoggerFactory.getLogger("api.http");

    private final TestConfig config;

    public HttpLogger(TestConfig config) {
        this.config = config;
    }

    public String start(String method, String url, Map<String, String> headers, String body) {
        String correlationId = UUID.randomUUID().toString();
        LOG.info("[{}] --> {} {}", correlationId, method, SecretMasker.url(url));
        SecretMasker.headers(headers).forEach((name, value) -> LOG.debug("[{}] --> {}: {}", correlationId, name, value));
        if (config.logBodies() && body != null && !body.isBlank()) {
            LOG.debug("[{}] --> body {}", correlationId, SecretMasker.truncate(SecretMasker.body(body), config.maxLoggedBodyChars()));
        }
        return correlationId;
    }

    public void finish(String correlationId, int status, long elapsedMs, Map<String, String> headers, String body) {
        LOG.info("[{}] <-- {} ({} ms)", correlationId, status, elapsedMs);
        SecretMasker.headers(headers).forEach((name, value) -> LOG.debug("[{}] <-- {}: {}", correlationId, name, value));
        if (config.logBodies() && body != null && !body.isBlank()) {
            LOG.debug("[{}] <-- body {}", correlationId, SecretMasker.truncate(SecretMasker.body(body), config.maxLoggedBodyChars()));
        }
    }

    public void retry(String correlationId, int attempt, int maxAttempts, Exception error) {
        LOG.warn("[{}] retry {}/{} after {}", correlationId, attempt, maxAttempts, error.getMessage());
    }
}
