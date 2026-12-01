package com.api.automation.parser;

import com.api.automation.model.ParsedCurl;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CurlParser {
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s'\"\\\\]+");

    public ParsedCurl parse(String rawCurl) {
        if (rawCurl == null || rawCurl.isBlank()) {
            throw new IllegalArgumentException("curl command is empty");
        }

        String normalized = normalize(rawCurl);
        List<String> tokens = tokenize(normalized);
        if (tokens.isEmpty() || !"curl".equalsIgnoreCase(tokens.get(0))) {
            throw new IllegalArgumentException("Input must start with curl");
        }

        String method = null;
        String url = null;
        String body = null;
        boolean insecure = false;
        String pendingFlag = null;
        Map<String, String> headers = new LinkedHashMap<>();

        for (int i = 1; i < tokens.size(); i++) {
            String token = tokens.get(i);

            if (pendingFlag != null) {
                switch (pendingFlag) {
                    case "method" -> method = token.toUpperCase(Locale.ROOT);
                    case "header" -> addHeader(headers, token);
                    case "data" -> body = appendData(body, token);
                    case "url" -> url = stripUrl(token);
                    case "user" -> addBasicAuth(headers, token);
                    case "user-agent" -> headers.put("User-Agent", token);
                    case "cookie" -> headers.put("Cookie", token);
                    default -> {
                    }
                }
                pendingFlag = null;
                continue;
            }

            int eq = token.startsWith("--") ? token.indexOf('=') : -1;
            if (eq > 2) {
                String flag = token.substring(0, eq);
                String val = token.substring(eq + 1);
                switch (flag) {
                    case "--request" -> method = val.toUpperCase(Locale.ROOT);
                    case "--header" -> addHeader(headers, val);
                    case "--data", "--data-raw", "--data-binary", "--data-ascii" -> {
                        body = appendData(body, val);
                        if (method == null) {
                            method = "POST";
                        }
                    }
                    case "--url" -> url = stripUrl(val);
                    case "--user" -> addBasicAuth(headers, val);
                    case "--user-agent" -> headers.put("User-Agent", val);
                    case "--cookie" -> headers.put("Cookie", val);
                    default -> {
                    }
                }
                continue;
            }

            switch (token) {
                case "-X", "--request" -> pendingFlag = "method";
                case "-H", "--header" -> pendingFlag = "header";
                case "-d", "--data", "--data-raw", "--data-binary", "--data-ascii" -> {
                    pendingFlag = "data";
                    if (method == null) {
                        method = "POST";
                    }
                }
                case "--url" -> pendingFlag = "url";
                case "-u", "--user" -> pendingFlag = "user";
                case "-A", "--user-agent" -> pendingFlag = "user-agent";
                case "-b", "--cookie" -> pendingFlag = "cookie";
                case "-k", "--insecure" -> insecure = true;
                case "-G", "--get" -> method = "GET";
                case "-I", "--head" -> method = "HEAD";
                case "-L", "--location", "-s", "--silent", "-S", "--show-error",
                     "-v", "--verbose", "-i", "--include", "--compressed",
                     "--http1.1", "--http2" -> {
                }
                default -> {
                    if (token.startsWith("-X") && token.length() > 2) {
                        method = token.substring(2).toUpperCase(Locale.ROOT);
                    } else if (looksLikeUrl(token)) {
                        url = stripUrl(token);
                    }
                }
            }
        }

        if (url == null) {
            Matcher matcher = URL_PATTERN.matcher(normalized);
            if (matcher.find()) {
                url = matcher.group();
            }
        }
        if (url == null) {
            throw new IllegalArgumentException("Could not find a URL in the curl command");
        }
        if (method == null) {
            method = body == null ? "GET" : "POST";
        }
        return new ParsedCurl(method, url, headers, body, insecure);
    }

    private static String normalize(String raw) {
        return raw.replace("\r\n", "\n")
                .replace("\\\n", " ")
                .replace("\\\r", " ")
                .trim();
    }

    private static List<String> tokenize(String command) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        Character quote = null;
        boolean ansiC = false;
        boolean escaped = false;
        boolean tokenStarted = false;

        for (int i = 0; i < command.length(); i++) {
            char c = command.charAt(i);
            if (escaped) {
                current.append(c);
                escaped = false;
                tokenStarted = true;
                continue;
            }
            if (quote == null) {
                if (c == '\\') {
                    escaped = true;
                    tokenStarted = true;
                    continue;
                }
                if (c == '$' && i + 1 < command.length() && command.charAt(i + 1) == '\'') {
                    quote = '\'';
                    ansiC = true;
                    tokenStarted = true;
                    i++;
                    continue;
                }
                if (c == '\'' || c == '"') {
                    quote = c;
                    ansiC = false;
                    tokenStarted = true;
                    continue;
                }
                if (Character.isWhitespace(c)) {
                    if (tokenStarted) {
                        tokens.add(current.toString());
                        current.setLength(0);
                        tokenStarted = false;
                    }
                    continue;
                }
                current.append(c);
                tokenStarted = true;
                continue;
            }

            if (ansiC && c == '\\' && i + 1 < command.length()) {
                char next = command.charAt(++i);
                switch (next) {
                    case 'n' -> current.append('\n');
                    case 'r' -> current.append('\r');
                    case 't' -> current.append('\t');
                    case '\\', '\'', '"' -> current.append(next);
                    default -> current.append('\\').append(next);
                }
                continue;
            }
            if (quote == '"' && c == '\\' && i + 1 < command.length()) {
                char next = command.charAt(i + 1);
                if (next == '"' || next == '\\' || next == '$') {
                    current.append(next);
                    i++;
                    continue;
                }
            }
            if (c == quote) {
                quote = null;
                ansiC = false;
            } else {
                current.append(c);
            }
        }
        if (tokenStarted) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private static String appendData(String existing, String next) {
        return existing == null ? next : existing + "&" + next;
    }

    private static void addBasicAuth(Map<String, String> headers, String userPass) {
        String encoded = Base64.getEncoder().encodeToString(userPass.getBytes(StandardCharsets.UTF_8));
        headers.put("Authorization", "Basic " + encoded);
    }

    private static void addHeader(Map<String, String> headers, String rawHeader) {
        int colon = rawHeader.indexOf(':');
        if (colon < 0) {
            headers.put(rawHeader.trim(), "");
            return;
        }
        headers.put(rawHeader.substring(0, colon).trim(), rawHeader.substring(colon + 1).trim());
    }

    private static boolean looksLikeUrl(String token) {
        String stripped = stripUrl(token);
        return stripped.startsWith("http://") || stripped.startsWith("https://");
    }

    private static String stripUrl(String token) {
        return token.trim().replaceAll("[\\\\,;]+$", "");
    }
}
