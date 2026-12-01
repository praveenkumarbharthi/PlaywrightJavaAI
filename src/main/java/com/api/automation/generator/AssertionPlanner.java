package com.api.automation.generator;

import com.api.automation.model.ApiSnapshot;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Iterator;
import java.util.Map;

public final class AssertionPlanner {
    private static final int MAX_ASSERTIONS = 12;

    public AssertionPlan plan(ApiSnapshot snapshot) {
        AssertionPlan.Builder builder = AssertionPlan.builder(snapshot.status())
                .json(snapshot.json());

        if (snapshot.responseHeaders().containsKey("content-type")) {
            builder.addHeader("content-type");
        }

        if (!snapshot.json()) {
            String body = snapshot.rawBody() == null ? "" : snapshot.rawBody().strip();
            if (!body.isBlank() && body.length() <= 80 && !body.contains("\n")) {
                builder.rawBodyContains(body);
            }
            return builder.build();
        }

        collect(snapshot.jsonBody(), "json", "", builder, 0);
        return builder.build();
    }

    private void collect(JsonNode node, String expression, String path, AssertionPlan.Builder builder, int depth) {
        if (builder.size() >= MAX_ASSERTIONS || depth > 4) {
            return;
        }
        if (node == null || node.isNull() || node.isMissingNode()) {
            builder.addJson(new AssertionPlan.JsonAssertion(path, expression, null, "null"));
            return;
        }
        if (node.isBoolean()) {
            builder.addJson(new AssertionPlan.JsonAssertion(path, expression, String.valueOf(node.booleanValue()), "boolean"));
            return;
        }
        if (node.isInt() || node.isLong() || node.isNumber()) {
            if (looksDynamic(path, node.asText())) {
                builder.addJson(new AssertionPlan.JsonAssertion(path, expression, null, "notBlank"));
            } else {
                builder.addJson(new AssertionPlan.JsonAssertion(path, expression, node.asText(), "number"));
            }
            return;
        }
        if (node.isTextual()) {
            builder.addJson(new AssertionPlan.JsonAssertion(path, expression, null, "notBlank"));
            return;
        }
        if (node.isArray()) {
            builder.addJson(new AssertionPlan.JsonAssertion(path, expression, String.valueOf(node.size()), "arrayNotEmpty"));
            if (!node.isEmpty()) {
                collect(node.get(0), expression + ".get(0)", path + "[0]", builder, depth + 1);
            }
            return;
        }
        if (node.isObject()) {
            builder.addJson(new AssertionPlan.JsonAssertion(path, expression, null, "object"));
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            int count = 0;
            while (fields.hasNext() && count < 6 && builder.size() < MAX_ASSERTIONS) {
                Map.Entry<String, JsonNode> field = fields.next();
                String nextExpr = expression + ".get(\"" + escapeJavaString(field.getKey()) + "\")";
                String nextPath = path.isBlank() ? field.getKey() : path + "." + field.getKey();
                collect(field.getValue(), nextExpr, nextPath, builder, depth + 1);
                count++;
            }
        }
    }

    private static String escapeJavaString(String raw) {
        return raw.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static boolean looksDynamic(String path, String value) {
        String field = lastField(path).toLowerCase();
        if (field.equals("id")
                || field.equals("uuid")
                || field.contains("token")
                || field.contains("date")
                || field.contains("time")
                || field.contains("created")
                || field.contains("updated")) {
            return true;
        }
        return value != null && value.matches("^[0-9a-fA-F-]{8,}$");
    }

    private static String lastField(String path) {
        String field = path.replaceAll("\\[\\d+\\]", "");
        int dot = field.lastIndexOf('.');
        return dot < 0 ? field : field.substring(dot + 1);
    }
}
