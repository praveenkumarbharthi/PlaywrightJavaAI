package com.api.automation.data;

import com.api.automation.model.Post;
import com.api.automation.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Test data loaders")
class TestDataLoaderTest {

    @Test
    @DisplayName("loads a JSON array into typed records")
    void loadsJsonList() {
        List<Post> posts = TestDataLoader.jsonList("data/posts.json", Post.class);

        assertThat(posts).hasSize(3);
        assertThat(posts.get(0).userId()).isEqualTo(1L);
        assertThat(posts.get(0).title()).isNotBlank();
    }

    @Test
    @DisplayName("loads a header CSV into typed records")
    void loadsCsv() {
        List<User> users = TestDataLoader.csv("data/users.csv", User.class);

        assertThat(users).hasSize(3);
        assertThat(users.get(0).username()).isEqualTo("Bret");
        assertThat(users.get(0).email()).isEqualTo("Sincere@april.biz");
    }
}
