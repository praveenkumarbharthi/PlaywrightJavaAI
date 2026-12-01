package com.api.automation.contract;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JsonSchemaInferrerTest {

    @Test
    void infersObjectAndArrayContracts() throws Exception {
        ObjectNode schema = new JsonSchemaInferrer().infer(new ObjectMapper().readTree("""
                [{"id":1,"name":"Ada"}]
                """));

        assertThat(schema.get("type").asText()).isEqualTo("array");
        assertThat(schema.get("minItems").asInt()).isEqualTo(1);
        assertThat(schema.get("items").get("type").asText()).isEqualTo("object");
        assertThat(schema.get("items").get("required").toString()).contains("id").contains("name");
    }

    @Test
    void omitsMinItemsForEmptyArrayAndHandlesPrimitives() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode emptyArraySchema = new JsonSchemaInferrer().infer(mapper.readTree("[]"));

        assertThat(emptyArraySchema.get("type").asText()).isEqualTo("array");
        assertThat(emptyArraySchema.has("minItems")).isFalse();

        ObjectNode objSchema = new JsonSchemaInferrer().infer(mapper.readTree("""
                {"ok":true,"score":9.5,"note":null}
                """));
        assertThat(objSchema.get("properties").get("ok").get("type").asText()).isEqualTo("boolean");
        assertThat(objSchema.get("properties").get("score").get("type").asText()).isEqualTo("number");
        assertThat(objSchema.get("properties").get("note").get("type").asText()).isEqualTo("null");
    }
}
