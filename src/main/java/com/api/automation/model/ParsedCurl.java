package com.api.automation.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ParsedCurl {
    private final String method;
    private final String url;
    private final Map<String, String> headers;
    private final String body;
    private final boolean insecure;

    public ParsedCurl(String method, String url, Map<String, String> headers, String body, boolean insecure) {
        this.method = method;
        this.url = url;
        this.headers = headers;
        this.body = body;
        this.insecure = insecure;
    }

    public String method() {
        return method;
    }

    public String url() {
        return url;
    }

    public Map<String, String> headers() {
        return headers;
    }

    public Optional<String> body() {
        return Optional.ofNullable(body);
    }

    public boolean insecure() {
        return insecure;
    }

    public String header(String name) {
        return headers.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    public String path() {
        int schemeEnd = url.indexOf("://");
        int pathStart = url.indexOf('/', schemeEnd < 0 ? 0 : schemeEnd + 3);
        if (pathStart < 0) {
            return "/";
        }
        int queryStart = url.indexOf('?', pathStart);
        return queryStart < 0 ? url.substring(pathStart) : url.substring(pathStart, queryStart);
    }

    public Map<String, String> queryParams() {
        Map<String, String> params = new LinkedHashMap<>();
        int queryStart = url.indexOf('?');
        if (queryStart < 0 || queryStart == url.length() - 1) {
            return params;
        }
        String query = url.substring(queryStart + 1);
        int hash = query.indexOf('#');
        if (hash >= 0) {
            query = query.substring(0, hash);
        }
        for (String pair : query.split("&")) {
            if (pair.isBlank()) {
                continue;
            }
            int eq = pair.indexOf('=');
            if (eq < 0) {
                params.put(pair, "");
            } else {
                params.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        return params;
    }

    public String suggestedClassName() {
        String[] segments = path().split("/");
        String lastMeaningful = "Api";
        for (String segment : segments) {
            if (segment.isBlank() || segment.matches("\\d+") || segment.contains("{")) {
                continue;
            }
            lastMeaningful = toPascal(segment.replaceAll("[^A-Za-z0-9]", " "));
        }
        return toPascal(method.toLowerCase()) + lastMeaningful + "ApiTest";
    }

    public String suggestedMethodName() {
        return "should" + toPascal(method.toLowerCase()) + toPascal(path().replaceAll("[^A-Za-z0-9]", " "));
    }

    private static String toPascal(String raw) {
        StringBuilder out = new StringBuilder();
        boolean nextUpper = true;
        for (char c : raw.toCharArray()) {
            if (!Character.isLetterOrDigit(c)) {
                nextUpper = true;
                continue;
            }
            out.append(nextUpper ? Character.toUpperCase(c) : c);
            nextUpper = false;
        }
        return out.isEmpty() ? "Endpoint" : out.toString();
    }
}
