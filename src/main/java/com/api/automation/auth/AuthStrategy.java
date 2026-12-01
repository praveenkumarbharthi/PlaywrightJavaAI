package com.api.automation.auth;

import java.util.Map;

public interface AuthStrategy {

    Map<String, String> headers();

    default String name() {
        return getClass().getSimpleName();
    }

    static AuthStrategy none() {
        return () -> Map.of();
    }
}
