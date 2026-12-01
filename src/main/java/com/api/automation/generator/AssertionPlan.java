package com.api.automation.generator;

import java.util.ArrayList;
import java.util.List;

public final class AssertionPlan {
    private final int expectedStatus;
    private final boolean json;
    private final List<JsonAssertion> jsonAssertions;
    private final List<String> requiredHeaders;
    private final String rawBodyContains;

    public AssertionPlan(
            int expectedStatus,
            boolean json,
            List<JsonAssertion> jsonAssertions,
            List<String> requiredHeaders,
            String rawBodyContains
    ) {
        this.expectedStatus = expectedStatus;
        this.json = json;
        this.jsonAssertions = jsonAssertions;
        this.requiredHeaders = requiredHeaders;
        this.rawBodyContains = rawBodyContains;
    }

    public int expectedStatus() {
        return expectedStatus;
    }

    public boolean json() {
        return json;
    }

    public List<JsonAssertion> jsonAssertions() {
        return jsonAssertions;
    }

    public List<String> requiredHeaders() {
        return requiredHeaders;
    }

    public String rawBodyContains() {
        return rawBodyContains;
    }

    public static final class JsonAssertion {
        private final String jsonPath;
        private final String javaExpression;
        private final String expectedLiteral;
        private final String kind;

        public JsonAssertion(String jsonPath, String javaExpression, String expectedLiteral, String kind) {
            this.jsonPath = jsonPath;
            this.javaExpression = javaExpression;
            this.expectedLiteral = expectedLiteral;
            this.kind = kind;
        }

        public String jsonPath() {
            return jsonPath;
        }

        public String javaExpression() {
            return javaExpression;
        }

        public String expectedLiteral() {
            return expectedLiteral;
        }

        public String kind() {
            return kind;
        }
    }

    public static Builder builder(int status) {
        return new Builder(status);
    }

    public static final class Builder {
        private final int expectedStatus;
        private boolean json;
        private final List<JsonAssertion> jsonAssertions = new ArrayList<>();
        private final List<String> requiredHeaders = new ArrayList<>();
        private String rawBodyContains;

        private Builder(int expectedStatus) {
            this.expectedStatus = expectedStatus;
        }

        public Builder json(boolean json) {
            this.json = json;
            return this;
        }

        public Builder addJson(JsonAssertion assertion) {
            jsonAssertions.add(assertion);
            return this;
        }

        public Builder addHeader(String header) {
            requiredHeaders.add(header);
            return this;
        }

        public Builder rawBodyContains(String value) {
            this.rawBodyContains = value;
            return this;
        }

        public int size() {
            return jsonAssertions.size();
        }

        public AssertionPlan build() {
            return new AssertionPlan(expectedStatus, json, jsonAssertions, requiredHeaders, rawBodyContains);
        }
    }
}
