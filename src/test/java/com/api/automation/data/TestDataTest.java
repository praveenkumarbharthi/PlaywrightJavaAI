package com.api.automation.data;

import com.api.automation.model.Post;
import com.api.automation.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Test data factories")
class TestDataTest {

    @Test
    @DisplayName("builds a post with a caller-supplied user id and no id")
    void buildsPosts() {
        Post post = TestData.post(7);

        assertThat(post.userId()).isEqualTo(7L);
        assertThat(post.id()).isNull();
        assertThat(post.title()).isNotBlank();
        assertThat(post.body()).isNotBlank();
    }

    @Test
    @DisplayName("builds a fully populated user")
    void buildsUsers() {
        User user = TestData.user();

        assertThat(user.name()).isNotBlank();
        assertThat(user.email()).contains("@");
        assertThat(user.address().city()).isNotBlank();
        assertThat(user.address().geo().lat()).isNotBlank();
        assertThat(user.company().name()).isNotBlank();
    }
}
