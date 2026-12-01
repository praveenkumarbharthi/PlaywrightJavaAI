# curl to framework mapping

When you paste a curl command, `CurlParser` turns it into a `ParsedCurl`, the CLI fires one
live request, and `PlaywrightTestGenerator` writes a runnable JUnit test plus an inferred JSON
schema. This document states exactly where every part of the curl lands.

## Flow

1. `CurlParser.parse(command)` -> `ParsedCurl(method, url, headers, body, insecure)`
2. `PlaywrightApiClient.execute(parsed)` -> one live HTTP call -> `ApiSnapshot`
3. `PlaywrightTestGenerator.generate(snapshot)` -> Java test + JSON schema on disk

Entry points: `mvn -q exec:java -Dexec.args="--curl '...'"` or `--file tmp/latest.curl`
(also `scripts/from-curl.sh`). See `com/api/automation/cli/CurlToTestCli.java`.

## curl element -> framework destination

| curl part | Parsed by (`CurlParser`) | Destination |
| --- | --- | --- |
| Request URL (bare token, `--url`, `--url=`) | url | `.url("...")` in the test; host may be rewritten by `api.base.url` (see below) |
| `-X`, `--request`, `--request=` (or inferred) | method | `.method("...")`; also the `@Tag` and `@Story` names |
| `-H`, `--header "K: V"`, `--header=` | headers map | `.header("K", "V")`; sensitive names become `.header("K", secret("API_..."))` |
| `-d`, `--data`, `--data-raw`, `--data-binary`, `--data-ascii` (incl. `=`, `$'...'`, repeated `-d`) | body | `.body("...")`; also sets method to `POST` if none given (repeated `-d` joined with `&`) |
| Query string in the URL | kept on url | preserved by `TestConfig.resolveUrl` (base path prefix + path + query carried over) |
| `-u`, `--user "u:p"` (or `--user=`) | `Authorization` header | Base64-encoded Basic auth emitted as `.header("Authorization", secret("API_AUTHORIZATION"))` |
| `-b`, `--cookie "..."` (or `--cookie=`) | `Cookie` header | emitted as `.header("Cookie", secret("API_COOKIE"))` |
| `-A`, `--user-agent "..."` (or `--user-agent=`) | `User-Agent` header | emitted as `.header("User-Agent", "...")` |
| `-G`, `--get` | method | forces `GET` |
| `-I`, `--head` | method | forces `HEAD` |
| `-k`, `--insecure` | insecure flag | parsed only; TLS is actually governed by `api.ignore.https.errors` (set that instead) |
| `-L -s -S -v -i --compressed --http1.1 --http2` | ignored | no effect |

Default method: `GET` when no body, `POST` when a body is present.

### Headers that are dropped on generate

`content-length`, `host`, `connection`, `accept-encoding`, `content-encoding`,
`transfer-encoding`, `keep-alive`, `proxy-connection` are parsed but not emitted into the
generated test (see `HeaderPolicy.skipOnGenerate`).

### Headers treated as secrets

`authorization`, `proxy-authorization`, `cookie`, `set-cookie`, `x-api-key`, `api-key`,
`x-auth-token`, `x-access-token`, `x-csrf-token`, or any name containing `token`, `secret`,
`password`. Their literal value is replaced by `secret("<ENV NAME>")`, where the env name is
`API_` + upper-snake of the header (`Authorization` -> `API_AUTHORIZATION`,
`X-Api-Key` -> `API_X_API_KEY`).

## URL resolution (`TestConfig.resolveUrl`)

| `api.base.url` | Recorded URL | Request sent |
| --- | --- | --- |
| unset | `https://api.example.com/posts?page=1` | used as-is |
| `https://staging.example.com` | `https://api.example.com/posts?page=1` | `https://staging.example.com/posts?page=1` (scheme + host replaced, path + query kept) |
| `https://staging.example.com/v2` | `https://api.example.com/posts?page=1` | `https://staging.example.com/v2/posts?page=1` (base path prefix preserved) |
| `https://staging.example.com` | `/posts` or `posts` | `https://staging.example.com/posts` |

So point a pasted curl at another environment by setting only the base URL.

## Configuration keys, environment variables, precedence

Keys are `api.*`. Sources are applied in this order; **later wins**:

1. Built-in defaults (`TestConfig.defaultProperties`)
2. Classpath `env/<env>.properties` (e.g. `env/dev.properties`; canonical `Environment` aliases like `stage` -> `staging` load first)
3. File `config/<env>.properties` (relative to the working directory)
4. Environment variables (the mapped subset below)
5. System properties starting with `api.` (`-Dapi.key=value`)

`<env>` comes from `-Denv`, else `ENV`, else `API_ENV`, else `dev`.

| Config key | Env variable | Default (dev) | Purpose |
| --- | --- | --- | --- |
| `api.base.url` | `API_BASE_URL` | (empty) | Base URL; overrides the host of recorded curls |
| `api.transport` | `API_TRANSPORT` | `playwright` | `playwright` or `rest-assured` |
| `api.timeout.ms` | `API_TIMEOUT_MS` | `30000` | Per-request timeout |
| `api.ignore.https.errors` | `API_IGNORE_HTTPS_ERRORS` | `false` | Accept self-signed/invalid TLS |
| `api.retry.count` | `API_RETRY_COUNT` | `2` | Retries for idempotent methods on 408/425/429/5xx |
| `api.retry.backoff.ms` | `API_RETRY_BACKOFF_MS` | `250` (`200` fallback) | Linear backoff between retries |
| `api.sla.ms` | `API_SLA_MS` | `8000` | Response-time SLA asserted by `assertWithinSla` |
| `api.log.bodies` | `API_LOG_BODIES` | `true` | Log request/response bodies |
| `api.log.max.body.chars` | `API_LOG_MAX_BODY_CHARS` | `4000` | Body truncation limit in logs |
| `api.auth.*` | `API_AUTH_TYPE` (type only) | `none` | Auth strategy selection (see below) |

Keys without an environment variable can still be set per run with `-Dapi.auth.header=...`
or in `config/<env>.properties`.

## Authentication

Auth headers in the curl are always mapped to `secret("API_...")` reads. To drive auth from
configuration instead, `AuthStrategies.fromConfig(config)` builds an `AuthStrategy` from
`api.auth.*`; `PlaywrightApiClient` and typed clients (`PostsClient`, `UsersClient`) apply
it via `.auth(strategy)`.

| `api.auth.type` | Required keys | Secret read (env var) |
| --- | --- | --- |
| `none` | - | - |
| `bearer` | - | `api.auth.token.env` (default `API_TOKEN`) |
| `apikey` | `api.auth.header` (default `X-API-Key`) | `api.auth.value.env` (default `API_AUTH_VALUE`) |
| `basic` | `api.auth.username` | `api.auth.password.env` (default `API_PASSWORD`) |
| `oauth2` | `api.auth.token.url` | `api.auth.client.id.env` (`API_CLIENT_ID`), `api.auth.client.secret.env` (`API_CLIENT_SECRET`); optional `api.auth.scope` |

Secrets are resolved by `EnvironmentSecretProvider`: the JVM system property of that name
first, then the environment variable. Missing required secrets fail fast with a clear error.

## What gets written

For a curl against `/posts` with method `POST`:

| Artifact | Path |
| --- | --- |
| JUnit test | `src/test/java/com/api/automation/tests/generated/PostPostsApiTest.java` |
| JSON schema | `src/test/resources/schemas/post-posts.json` |

Class and method names are derived from the method + last meaningful path segment
(`ParsedCurl.suggestedClassName` / `suggestedMethodName`).

## Worked example

```
curl -X POST 'https://jsonplaceholder.typicode.com/posts' \
  -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer abc123' \
  -d '{"title":"hello","body":"world","userId":1}'
```

Becomes:

```java
HttpRequestSpec.Builder request = HttpRequestSpec.builder()
        .method("POST")
        .url("https://jsonplaceholder.typicode.com/posts")
        .header("Content-Type", "application/json")
        .header("Authorization", secret("API_AUTHORIZATION"))
        .body("{\"title\":\"hello\",\"body\":\"world\",\"userId\":1}");
```

Set `API_AUTHORIZATION=Bearer abc123` (or the `API_AUTHORIZATION` JVM system property) to run it.
With `API_BASE_URL=https://staging.example.com` the request would go to
`https://staging.example.com/posts`.

## Not parsed from curl

`-F`/`--form` (multipart) and `--oauth2-bearer` are not extracted by `CurlParser`. Configure
these through `api.auth.*` and the request spec instead.
