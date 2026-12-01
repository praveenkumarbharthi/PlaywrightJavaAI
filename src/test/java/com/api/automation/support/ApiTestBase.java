package com.api.automation.support;

import com.api.automation.config.TestConfig;
import com.api.automation.contract.JsonContractValidator;
import com.api.automation.contract.JsonSchemaInferrer;
import com.api.automation.http.ApiTransport;
import com.api.automation.http.HttpExchange;
import com.api.automation.http.HttpRequestSpec;
import com.api.automation.http.TransportFactory;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import static org.assertj.core.api.Assertions.assertThat;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
public abstract class ApiTestBase {
    private final JsonContractValidator contracts = new JsonContractValidator();
    private final JsonSchemaInferrer schemaInferrer = new JsonSchemaInferrer();

    protected TestConfig config;
    protected ApiTransport http;

    @BeforeAll
    protected void startApi() {
        config = TestConfig.load();
        http = TransportFactory.create(config);
    }

    @AfterAll
    protected void stopApi() {
        if (http != null) {
            http.close();
        }
    }

    protected HttpExchange execute(HttpRequestSpec request) {
        HttpExchange exchange = http.execute(request);
        AllureSupport.attachExchange(exchange);
        return exchange;
    }

    protected String secret(String name) {
        return config.secret(name);
    }

    protected JsonNode json(HttpExchange exchange) {
        return exchange.jsonBody();
    }

    protected void assertWithinSla(HttpExchange exchange) {
        assertThat(exchange.elapsedMs())
                .as("SLA %d ms exceeded for %s %s", config.slaMs(), exchange.request().method(), exchange.request().url())
                .isLessThanOrEqualTo(config.slaMs());
    }

    protected void assertJsonSchema(HttpExchange exchange, String schemaClasspath) {
        assertThat(exchange.json()).as("response is JSON").isTrue();
        assertThat(contracts.violations(schemaClasspath, exchange.jsonBody()))
                .as("JSON schema violations for %s", schemaClasspath)
                .isEmpty();
    }

    protected JsonNode inferSchema(JsonNode body) {
        return schemaInferrer.infer(body);
    }
}
