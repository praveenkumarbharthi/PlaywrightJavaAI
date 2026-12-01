package com.api.automation.contract;

import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Iterator;
import java.util.Map;

public final class JsonSchemaInferrer {
    private static final int MAX_DEPTH = 5;

    public ObjectNode infer(JsonNode node) {
        return infer(node, 0);
    }

    private ObjectNode infer(JsonNode node, int depth) {
        ObjectNode schema = JsonSupport.mapper().createObjectNode();
        if (node == null || node.isNull() || node.isMissingNode()) {
            schema.put("type", "null");
            return schema;
        }
        if (node.isBoolean()) {
            schema.put("type", "boolean");
            return schema;
        }
        if (node.isInt() || node.isLong()) {
            schema.put("type", "integer");
            return schema;
        }
        if (node.isNumber()) {
            schema.put("type", "number");
            return schema;
        }
        if (node.isTextual()) {
            schema.put("type", "string");
            schema.put("minLength", 1);
            return schema;
        }
        if (node.isArray()) {
            schema.put("type", "array");
            if (!node.isEmpty()) {
                schema.put("minItems", 1);
                if (depth < MAX_DEPTH) {
                    schema.set("items", infer(node.get(0), depth + 1));
                }
            }
            return schema;
        }
        schema.put("type", "object");
        ObjectNode properties = JsonSupport.mapper().createObjectNode();
        ArrayNode required = JsonSupport.mapper().createArrayNode();
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        int count = 0;
        while (fields.hasNext() && count < 20 && depth < MAX_DEPTH) {
            Map.Entry<String, JsonNode> field = fields.next();
            properties.set(field.getKey(), infer(field.getValue(), depth + 1));
            required.add(field.getKey());
            count++;
        }
        schema.set("properties", properties);
        schema.set("required", required);
        schema.put("additionalProperties", true);
        return schema;
    }
}
