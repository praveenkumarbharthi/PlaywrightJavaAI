package com.api.automation.client;

import com.api.automation.auth.AuthStrategies;
import com.api.automation.auth.AuthStrategy;
import com.api.automation.config.TestConfig;
import com.api.automation.http.ApiTransport;
import com.api.automation.http.TransportFactory;
import com.api.automation.model.Post;

import java.util.List;
import java.util.Map;

public final class PostsClient extends BaseApiClient {

    public PostsClient(TestConfig config) {
        this(config, TransportFactory.create(config), AuthStrategies.fromConfig(config));
    }

    public PostsClient(TestConfig config, ApiTransport transport, AuthStrategy auth) {
        super(config, transport, auth);
    }

    public ApiResponse<List<Post>> list() {
        return getList("/posts", Post.class);
    }

    public ApiResponse<List<Post>> listByUser(long userId) {
        return getList("/posts", Map.of("userId", Long.toString(userId)), Post.class);
    }

    public ApiResponse<Post> byId(long id) {
        return get("/posts/" + id, Post.class);
    }

    public ApiResponse<Post> create(Post post) {
        return post("/posts", post, Post.class);
    }
}
