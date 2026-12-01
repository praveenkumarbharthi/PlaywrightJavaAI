package com.api.automation.support;

import com.api.automation.client.ApiResponse;
import com.api.automation.http.HttpExchange;
import com.api.automation.security.SecretMasker;
import com.fasterxml.jackson.databind.JsonNode;
import io.qameta.allure.Allure;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class AllureSupport {

    private AllureSupport() {
    }

    public static void attach(ApiResponse<?> response) {
        attachExchange(response.exchange());
    }

    public static void attachExchange(HttpExchange exchange) {
        attachText("request", requestMarkdown(exchange));
        attachText("response", responseMarkdown(exchange));
        if (exchange.json()) {
            attachJson("response.json", exchange.jsonBody());
        }
    }

    public static void attachJson(String name, JsonNode json) {
        attach(name, json == null ? "null" : json.toPrettyString(), "application/json", "json");
    }

    public static void attachText(String name, String content) {
        attach(name, content == null ? "" : content, "text/markdown", "md");
    }

    private static void attach(String name, String content, String type, String extension) {
        Allure.addAttachment(name, type,
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), extension);
    }

    private static String requestMarkdown(HttpExchange exchange) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("**")
                .append(exchange.request().method())
                .append("** `")
                .append(SecretMasker.url(exchange.request().url()))
                .append("`\n\n");
        Map<String, String> headers = SecretMasker.headers(exchange.request().headers());
        if (!headers.isEmpty()) {
            markdown.append("| header | value |\n| --- | --- |\n");
            headers.forEach((name, value) -> markdown.append("| ").append(name).append(" | ")
                    .append(value).append(" |\n"));
            markdown.append('\n');
        }
        exchange.request().body().ifPresent(body -> markdown.append("```json\n")
                .append(SecretMasker.body(body)).append("\n```\n"));
        return markdown.toString();
    }

    private static String responseMarkdown(HttpExchange exchange) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("**HTTP ")
                .append(exchange.status())
                .append("** in ")
                .append(exchange.elapsedMs())
                .append(" ms (correlationId `")
                .append(exchange.correlationId())
                .append("`)\n\n");
        Map<String, String> headers = SecretMasker.headers(exchange.responseHeaders());
        if (!headers.isEmpty()) {
            markdown.append("| header | value |\n| --- | --- |\n");
            headers.forEach((name, value) -> markdown.append("| ").append(name).append(" | ")
                    .append(value).append(" |\n"));
            markdown.append('\n');
        }
        String body = exchange.rawBody();
        if (body != null && !body.isBlank()) {
            markdown.append("```json\n").append(SecretMasker.body(body)).append("\n```\n");
        }
        return markdown.toString();
    }
}
