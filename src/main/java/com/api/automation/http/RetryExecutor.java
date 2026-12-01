package com.api.automation.http;

import com.api.automation.config.TestConfig;
import com.api.automation.logging.HttpLogger;
import com.microsoft.playwright.TimeoutError;

import java.net.SocketTimeoutException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

final class RetryExecutor {

    private final TestConfig config;
    private final HttpLogger logger;

    RetryExecutor(TestConfig config, HttpLogger logger) {
        this.config = config;
        this.logger = logger;
    }

    HttpExchange run(HttpRequestSpec resolved, String correlationId, Supplier<HttpExchange> attempt) {
        int maxAttempts = Math.max(1, config.retryCount() + 1);
        Exception lastError = null;
        for (int attemptNumber = 1; attemptNumber <= maxAttempts; attemptNumber++) {
            try {
                HttpExchange exchange = attempt.get();
                logger.finish(correlationId, exchange.status(), exchange.elapsedMs(),
                        exchange.responseHeaders(), exchange.rawBody());
                if (isIdempotent(resolved.method())
                        && shouldRetryStatus(exchange.status())
                        && attemptNumber < maxAttempts) {
                    logger.retry(correlationId, attemptNumber, maxAttempts,
                            new IllegalStateException("HTTP " + exchange.status()));
                    sleep(config.retryBackoffMs() * attemptNumber);
                    continue;
                }
                return exchange;
            } catch (Exception error) {
                lastError = error;
                if (!isIdempotent(resolved.method()) || !shouldRetryException(error) || attemptNumber >= maxAttempts) {
                    if (error instanceof RuntimeException runtime) {
                        throw runtime;
                    }
                    throw new IllegalStateException("API request failed: " + error.getMessage(), error);
                }
                logger.retry(correlationId, attemptNumber, maxAttempts, error);
                sleep(config.retryBackoffMs() * attemptNumber);
            }
        }
        throw new IllegalStateException("API request failed after retries", lastError);
    }

    private static boolean isIdempotent(String method) {
        return switch (method.toUpperCase(Locale.ROOT)) {
            case "GET", "HEAD", "PUT", "DELETE", "OPTIONS" -> true;
            default -> false;
        };
    }

    private static boolean shouldRetryStatus(int status) {
        return status == 408 || status == 425 || status == 429 || status >= 500;
    }

    private static boolean shouldRetryException(Throwable error) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable current = error;
        while (current != null && visited.add(current)) {
            if (current instanceof TimeoutError
                    || current instanceof SocketTimeoutException
                    || current instanceof TimeoutException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains("timeout")) {
                return true;
            }
            if (current.getClass().getName().toLowerCase(Locale.ROOT).contains("timeout")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(Math.max(0, millis));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
