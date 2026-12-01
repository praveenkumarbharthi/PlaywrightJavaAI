package com.api.automation.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

public final class TestConfig {
    private final String env;
    private final Properties properties;
    private final SecretProvider secretProvider;

    private TestConfig(String env, Properties properties, SecretProvider secretProvider) {
        this.env = env;
        this.properties = properties;
        this.secretProvider = secretProvider;
    }

    public static TestConfig load() {
        return load(detectEnv());
    }

    public static TestConfig load(String env) {
        String normalizedEnv = env == null || env.isBlank() ? "dev" : env.trim().toLowerCase(Locale.ROOT);
        String canonicalEnv = Environment.from(normalizedEnv).id();
        Properties properties = defaultProperties();
        overlayClasspath(properties, "env/" + canonicalEnv + ".properties");
        if (!canonicalEnv.equals(normalizedEnv)) {
            overlayClasspath(properties, "env/" + normalizedEnv + ".properties");
        }
        overlayFile(properties, Path.of("config", canonicalEnv + ".properties"));
        if (!canonicalEnv.equals(normalizedEnv)) {
            overlayFile(properties, Path.of("config", normalizedEnv + ".properties"));
        }
        overlayEnvVars(properties);
        overlaySystemProperties(properties);
        return new TestConfig(normalizedEnv, properties, new EnvironmentSecretProvider());
    }

    public String env() {
        return env;
    }

    public Environment environment() {
        return Environment.from(env);
    }

    public Optional<String> baseUrl() {
        return optional("api.base.url");
    }

    public int timeoutMs() {
        return intValue("api.timeout.ms", 30_000);
    }

    public boolean ignoreHttpsErrors() {
        return booleanValue("api.ignore.https.errors", false);
    }

    public int retryCount() {
        return intValue("api.retry.count", 2);
    }

    public long retryBackoffMs() {
        return longValue("api.retry.backoff.ms", 200);
    }

    public long slaMs() {
        return longValue("api.sla.ms", 8_000);
    }

    public boolean logBodies() {
        return booleanValue("api.log.bodies", true);
    }

    public int maxLoggedBodyChars() {
        return intValue("api.log.max.body.chars", 4_000);
    }

    public String resolveUrl(String recordedUrl) {
        if (recordedUrl == null || recordedUrl.isBlank()) {
            throw new IllegalArgumentException("URL is required");
        }
        Optional<String> base = baseUrl();
        if (base.isEmpty()) {
            return recordedUrl;
        }
        String trimmedBase = trimSlash(base.get());
        if (recordedUrl.startsWith("/")) {
            return trimmedBase + recordedUrl;
        }
        if (!recordedUrl.contains("://")) {
            return trimmedBase + "/" + recordedUrl;
        }
        URI recorded = URI.create(recordedUrl);
        URI override = URI.create(trimmedBase);
        String basePath = override.getRawPath() == null ? "" : trimSlash(override.getRawPath());
        String recordedPath = recorded.getRawPath() == null || recorded.getRawPath().isBlank() ? "/" : recorded.getRawPath();
        String mergedPath = !basePath.isEmpty() && !recordedPath.startsWith(basePath + "/") && !recordedPath.equals(basePath)
                ? basePath + recordedPath
                : recordedPath;
        String query = recorded.getRawQuery();
        return override.getScheme() + "://" + override.getAuthority()
                + mergedPath
                + (query == null ? "" : "?" + query);
    }

    public String secret(String name) {
        return secretProvider.get(name).orElseThrow(() -> new IllegalStateException(
                "Missing required secret '" + name + "'. Export it or add it to your local environment."));
    }

    public Optional<String> optionalSecret(String name) {
        return secretProvider.get(name);
    }

    public String get(String key) {
        return properties.getProperty(key);
    }

    public Optional<String> optional(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.trim());
    }

    public TestConfig withOverride(String key, String value) {
        Properties copy = new Properties();
        copy.putAll(properties);
        if (value == null) {
            copy.remove(key);
        } else {
            copy.setProperty(key, value);
        }
        return new TestConfig(env, copy, secretProvider);
    }

    private int intValue(String key, int fallback) {
        return optional(key).map(Integer::parseInt).orElse(fallback);
    }

    private long longValue(String key, long fallback) {
        return optional(key).map(Long::parseLong).orElse(fallback);
    }

    private boolean booleanValue(String key, boolean fallback) {
        return optional(key).map(Boolean::parseBoolean).orElse(fallback);
    }

    public static String detectEnv() {
        return firstNonBlank(
                System.getProperty("env"),
                System.getenv("ENV"),
                System.getenv("API_ENV"),
                "dev"
        ).toLowerCase(Locale.ROOT);
    }

    private static Properties defaultProperties() {
        Properties properties = new Properties();
        properties.setProperty("api.timeout.ms", "30000");
        properties.setProperty("api.ignore.https.errors", "false");
        properties.setProperty("api.retry.count", "2");
        properties.setProperty("api.retry.backoff.ms", "200");
        properties.setProperty("api.sla.ms", "8000");
        properties.setProperty("api.log.bodies", "true");
        properties.setProperty("api.log.max.body.chars", "4000");
        return properties;
    }

    private static void overlayClasspath(Properties properties, String resource) {
        try (InputStream in = TestConfig.class.getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException ignored) {
            // optional resource
        }
    }

    private static void overlayFile(Properties properties, Path path) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try (InputStream in = Files.newInputStream(path)) {
            properties.load(in);
        } catch (IOException ignored) {
            // optional override file
        }
    }

    private static void overlayEnvVars(Properties properties) {
        putIfPresent(properties, "api.base.url", System.getenv("API_BASE_URL"));
        putIfPresent(properties, "api.transport", System.getenv("API_TRANSPORT"));
        putIfPresent(properties, "api.timeout.ms", System.getenv("API_TIMEOUT_MS"));
        putIfPresent(properties, "api.ignore.https.errors", System.getenv("API_IGNORE_HTTPS_ERRORS"));
        putIfPresent(properties, "api.retry.count", System.getenv("API_RETRY_COUNT"));
        putIfPresent(properties, "api.retry.backoff.ms", System.getenv("API_RETRY_BACKOFF_MS"));
        putIfPresent(properties, "api.sla.ms", System.getenv("API_SLA_MS"));
        putIfPresent(properties, "api.log.bodies", System.getenv("API_LOG_BODIES"));
        putIfPresent(properties, "api.log.max.body.chars", System.getenv("API_LOG_MAX_BODY_CHARS"));
        putIfPresent(properties, "api.auth.type", System.getenv("API_AUTH_TYPE"));
    }

    private static void overlaySystemProperties(Properties properties) {
        for (String name : System.getProperties().stringPropertyNames()) {
            if (name.startsWith("api.")) {
                properties.setProperty(name, System.getProperty(name));
            }
        }
    }

    private static void putIfPresent(Properties properties, String key, String value) {
        if (value != null && !value.isBlank()) {
            properties.setProperty(key, value);
        }
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private static String trimSlash(String value) {
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
