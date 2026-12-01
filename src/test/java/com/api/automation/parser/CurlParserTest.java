package com.api.automation.parser;

import com.api.automation.model.ParsedCurl;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurlParserTest {

    private final CurlParser parser = new CurlParser();

    @Test
    void parsesGetWithHeaders() {
        ParsedCurl parsed = parser.parse("""
                curl -X GET 'https://jsonplaceholder.typicode.com/posts/1' \\
                  -H 'Accept: application/json'
                """);

        assertThat(parsed.method()).isEqualTo("GET");
        assertThat(parsed.url()).isEqualTo("https://jsonplaceholder.typicode.com/posts/1");
        assertThat(parsed.header("Accept")).isEqualTo("application/json");
        assertThat(parsed.suggestedClassName()).isEqualTo("GetPostsApiTest");
    }

    @Test
    void parsesPostWithJsonBody() {
        ParsedCurl parsed = parser.parse("""
                curl --request POST 'https://jsonplaceholder.typicode.com/posts' \\
                  --header 'Content-Type: application/json' \\
                  --data-raw '{"title":"foo","body":"bar","userId":1}'
                """);

        assertThat(parsed.method()).isEqualTo("POST");
        assertThat(parsed.body()).contains("{\"title\":\"foo\",\"body\":\"bar\",\"userId\":1}");
        assertThat(parsed.header("Content-Type")).isEqualTo("application/json");
    }

    @Test
    void infersPostWhenOnlyDataFlagIsPresent() {
        ParsedCurl parsed = parser.parse("curl https://httpbin.org/post -d 'name=playwright'");

        assertThat(parsed.method()).isEqualTo("POST");
        assertThat(parsed.body()).contains("name=playwright");
    }

    @Test
    void parsesLocationFlagWithoutChangingMethod() {
        ParsedCurl parsed = parser.parse("curl --location 'https://fake-json-api.mock.beeceptor.com/users'");

        assertThat(parsed.method()).isEqualTo("GET");
        assertThat(parsed.url()).isEqualTo("https://fake-json-api.mock.beeceptor.com/users");
        assertThat(parsed.suggestedClassName()).isEqualTo("GetUsersApiTest");
    }

    @Test
    void parsesDoubleQuotedEscapedJsonAndAnsiCAndFlags() {
        ParsedCurl parsed = parser.parse("""
                curl -k -u 'alice:s3cr3t' --url=https://api.example.test/v1/items?a=1 \\
                  --header="Content-Type: application/json" \\
                  -d "{\\"name\\":\\"Ada\\",\\"note\\":\\"a\\\\b\\"}"
                """);

        assertThat(parsed.insecure()).isTrue();
        assertThat(parsed.method()).isEqualTo("POST");
        assertThat(parsed.url()).isEqualTo("https://api.example.test/v1/items?a=1");
        assertThat(parsed.header("Authorization")).startsWith("Basic ");
        assertThat(parsed.header("Content-Type")).isEqualTo("application/json");
        assertThat(parsed.body()).contains("{\"name\":\"Ada\",\"note\":\"a\\b\"}");
        assertThat(parsed.queryParams()).containsEntry("a", "1");
    }

    @Test
    void parsesAnsiCQuotingAndGetHeadOverrides() {
        ParsedCurl ansi = parser.parse("curl https://api.example.test/items -d $'{\\n  \"a\": 1\\n}'");
        assertThat(ansi.body()).contains("{\n  \"a\": 1\n}");

        ParsedCurl head = parser.parse("curl -I https://api.example.test/items");
        assertThat(head.method()).isEqualTo("HEAD");

        ParsedCurl getWithData = parser.parse("curl -G https://api.example.test/items -d a=1 -d b=2");
        assertThat(getWithData.method()).isEqualTo("GET");
        assertThat(getWithData.body()).contains("a=1&b=2");
    }

    @Test
    void rejectsInvalidCurls() {
        assertThatThrownBy(() -> parser.parse(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parser.parse("wget https://example.test")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parser.parse("curl -X GET")).isInstanceOf(IllegalArgumentException.class);
    }
}
