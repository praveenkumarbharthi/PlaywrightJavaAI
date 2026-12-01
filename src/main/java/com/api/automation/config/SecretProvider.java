package com.api.automation.config;

import java.util.Optional;

public interface SecretProvider {

    Optional<String> get(String name);
}
