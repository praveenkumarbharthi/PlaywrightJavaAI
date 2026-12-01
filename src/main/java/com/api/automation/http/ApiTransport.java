package com.api.automation.http;

public interface ApiTransport extends AutoCloseable {

    HttpExchange execute(HttpRequestSpec request);

    @Override
    void close();
}
