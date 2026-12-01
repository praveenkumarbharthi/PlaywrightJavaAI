package com.api.automation.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Post(Long userId, Long id, String title, String body) {

    public static Post of(long userId, String title, String body) {
        return new Post(userId, null, title, body);
    }
}
