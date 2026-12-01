package com.api.automation.contract;

import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class JsonContractValidator {
    private static final String SCHEMA_ROOT = "schemas/";

    private final JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);

    public JsonSchema load(String schemaClasspath) {
        String resource = schemaClasspath.startsWith(SCHEMA_ROOT) ? schemaClasspath : SCHEMA_ROOT + schemaClasspath;
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing JSON schema resource: " + resource);
            }
            return factory.getSchema(JsonSupport.mapper().readTree(in));
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load JSON schema " + resource, e);
        }
    }

    public Set<ValidationMessage> validate(String schemaClasspath, JsonNode body) {
        return load(schemaClasspath).validate(body);
    }

    public List<String> violations(String schemaClasspath, JsonNode body) {
        return validate(schemaClasspath, body).stream()
                .map(ValidationMessage::getMessage)
                .sorted()
                .collect(Collectors.toList());
    }

    public void assertValid(String schemaClasspath, JsonNode body) {
        List<String> violations = violations(schemaClasspath, body);
        if (!violations.isEmpty()) {
            throw new IllegalStateException("JSON schema violations for " + schemaClasspath + ": "
                    + String.join("; ", violations));
        }
    }
}
