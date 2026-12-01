package com.api.automation.generator;

import com.api.automation.contract.JsonSchemaInferrer;
import com.api.automation.json.JsonSupport;
import com.api.automation.model.ApiSnapshot;
import com.api.automation.model.ParsedCurl;
import com.api.automation.security.HeaderPolicy;

import java.util.Locale;
import java.util.Map;

public final class PlaywrightTestGenerator {
    private final AssertionPlanner planner = new AssertionPlanner();
    private final JsonSchemaInferrer schemaInferrer = new JsonSchemaInferrer();

    public GeneratedTest generate(ApiSnapshot snapshot) {
        ParsedCurl request = snapshot.request();
        AssertionPlan plan = planner.plan(snapshot);
        String className = request.suggestedClassName();
        String methodName = request.suggestedMethodName();
        String schemaName = schemaName(request);
        String schemaJson = snapshot.json() ? pretty(schemaInferrer.infer(snapshot.jsonBody())) : null;
        String source = render(className, methodName, schemaName, request, plan);
        return new GeneratedTest(className, methodName, source, plan, schemaName, schemaJson);
    }

    private String render(String className, String methodName, String schemaName, ParsedCurl request, AssertionPlan plan) {
        StringBuilder out = new StringBuilder();
        out.append("package com.api.automation.tests.generated;\n\n");
        out.append("import com.api.automation.http.HttpExchange;\n");
        out.append("import com.api.automation.http.HttpRequestSpec;\n");
        out.append("import com.api.automation.support.ApiTestBase;\n");
        if (plan.json()) {
            out.append("import com.fasterxml.jackson.databind.JsonNode;\n");
        }
        out.append("import io.qameta.allure.Epic;\n");
        out.append("import io.qameta.allure.Feature;\n");
        out.append("import io.qameta.allure.Story;\n");
        out.append("import org.junit.jupiter.api.DisplayName;\n");
        out.append("import org.junit.jupiter.api.Tag;\n");
        out.append("import org.junit.jupiter.api.Test;\n\n");
        out.append("import static org.assertj.core.api.Assertions.assertThat;\n\n");
        out.append("@Tag(\"generated\")\n");
        out.append("@Tag(\"smoke\")\n");
        out.append("@Epic(\"API contracts\")\n");
        out.append("@Feature(\"").append(escape(featureName(request))).append("\")\n");
        out.append("class ").append(className).append(" extends ApiTestBase {\n\n");
        out.append("    @Test\n");
        out.append("    @Tag(\"").append(request.method().toLowerCase(Locale.ROOT)).append("\")\n");
        out.append("    @Story(\"").append(escape(request.method() + " " + request.path())).append("\")\n");
        out.append("    @DisplayName(\"").append(escape(request.method() + " " + request.path())).append("\")\n");
        out.append("    void ").append(methodName).append("() {\n");
        out.append("        HttpRequestSpec.Builder request = HttpRequestSpec.builder()\n");
        out.append("                .method(\"").append(request.method()).append("\")\n");
        out.append("                .url(\"").append(escape(request.url())).append("\")");
        for (Map.Entry<String, String> header : request.headers().entrySet()) {
            if (HeaderPolicy.skipOnGenerate(header.getKey())) {
                continue;
            }
            out.append("\n                .header(\"").append(escape(header.getKey())).append("\", ");
            if (HeaderPolicy.sensitive(header.getKey())) {
                out.append("secret(\"").append(HeaderPolicy.secretEnvName(header.getKey())).append("\")");
            } else {
                out.append("\"").append(escape(header.getValue())).append("\"");
            }
            out.append(")");
        }
        if (request.body().isPresent()) {
            out.append("\n                .body(").append(textBlock(request.body().get())).append(")");
        }
        out.append(";\n\n");
        out.append("        HttpExchange exchange = execute(request.build());\n\n");
        out.append("        assertThat(exchange.status()).isEqualTo(").append(plan.expectedStatus()).append(");\n");
        out.append("        assertWithinSla(exchange);\n");
        for (String header : plan.requiredHeaders()) {
            out.append("        assertThat(exchange.responseHeaders().get(\"").append(header).append("\")).isNotBlank();\n");
        }
        if (plan.json()) {
            out.append("        assertJsonSchema(exchange, \"").append(schemaName).append("\");\n");
            out.append("        JsonNode json = exchange.jsonBody();\n");
            out.append("        assertThat(json).isNotNull();\n");
            for (AssertionPlan.JsonAssertion assertion : plan.jsonAssertions()) {
                out.append("        ").append(renderAssertion(assertion)).append("\n");
            }
        } else if (plan.rawBodyContains() != null) {
            out.append("        assertThat(exchange.rawBody()).contains(\"").append(escape(plan.rawBodyContains())).append("\");\n");
        }
        out.append("    }\n");
        out.append("}\n");
        return out.toString();
    }

    private static String renderAssertion(AssertionPlan.JsonAssertion assertion) {
        String expr = assertion.javaExpression();
        return switch (assertion.kind()) {
            case "null" -> "assertThat(" + expr + ".isNull()).isTrue();";
            case "boolean" -> "assertThat(" + expr + ".asBoolean()).isEqualTo(" + assertion.expectedLiteral() + ");";
            case "number" -> "assertThat(" + expr + ".asText()).isEqualTo(\"" + escape(assertion.expectedLiteral()) + "\");";
            case "string" -> "assertThat(" + expr + ".asText()).isEqualTo(\"" + escape(assertion.expectedLiteral()) + "\");";
            case "notBlank" -> "assertThat(" + expr + ".asText()).isNotBlank();";
            case "arraySize" -> "assertThat(" + expr + ".isArray()).isTrue();\n        assertThat(" + expr + ".size()).isEqualTo(" + assertion.expectedLiteral() + ");";
            case "arrayNotEmpty" -> "assertThat(" + expr + ".isArray()).isTrue();\n        assertThat(" + expr + ".size()).isGreaterThan(0);";
            case "object" -> "assertThat(" + expr + ".isObject()).isTrue();";
            default -> "assertThat(" + expr + ").isNotNull();";
        };
    }

    private static String schemaName(ParsedCurl request) {
        String resource = request.suggestedClassName()
                .replaceFirst("^(Get|Post|Put|Patch|Delete|Head|Options)", "")
                .replace("ApiTest", "");
        String kebab = resource.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT);
        return request.method().toLowerCase(Locale.ROOT) + "-" + kebab + ".json";
    }

    private static String featureName(ParsedCurl request) {
        String first = request.path().replaceFirst("^/", "").split("/")[0];
        return first.isBlank() ? "root" : first;
    }

    private static String pretty(Object node) {
        try {
            return JsonSupport.mapper().writerWithDefaultPrettyPrinter().writeValueAsString(node) + "\n";
        } catch (Exception e) {
            throw new IllegalStateException("Unable to serialize inferred JSON schema", e);
        }
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private static String textBlock(String body) {
        if (body.contains("\n")) {
            String escaped = body.replace("\\", "\\\\").replace("\"\"\"", "\\\"\\\"\\\"");
            return "\"\"\"\n" + escaped + "\"\"\"";
        }
        return "\"" + escape(body) + "\"";
    }

    public record GeneratedTest(
            String className,
            String methodName,
            String source,
            AssertionPlan plan,
            String schemaName,
            String schemaJson
    ) {
        public String relativePath() {
            return "src/test/java/com/api/automation/tests/generated/" + className + ".java";
        }

        public String schemaPath() {
            return schemaJson == null ? null : "src/test/resources/schemas/" + schemaName;
        }
    }
}
