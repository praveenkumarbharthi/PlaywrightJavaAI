package com.api.automation.client;

import com.api.automation.auth.AuthStrategies;
import com.api.automation.auth.AuthStrategy;
import com.api.automation.config.TestConfig;
import com.api.automation.http.ApiTransport;
import com.api.automation.http.TransportFactory;
import com.api.automation.model.User;

import java.util.List;

public final class UsersClient extends BaseApiClient {

    public UsersClient(TestConfig config) {
        this(config, TransportFactory.create(config), AuthStrategies.fromConfig(config));
    }

    public UsersClient(TestConfig config, ApiTransport transport, AuthStrategy auth) {
        super(config, transport, auth);
    }

    public ApiResponse<List<User>> list() {
        return getList("/users", User.class);
    }

    public ApiResponse<User> byId(long id) {
        return get("/users/" + id, User.class);
    }
}
