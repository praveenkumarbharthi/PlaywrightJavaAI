# Architecture

Technical reference for the Playwright Java API automation framework. Covers component
responsibilities, the end-to-end generation pipeline, configuration precedence, and the
extension points you touch most often.

For quickstart see [README.md](../README.md). For the curl-in-chat workflow see
[.ai/instructions.md](../.ai/instructions.md). For baseline HTTP test cases see
[BASELINE-TEST-CASES.md](BASELINE-TEST-CASES.md). For the contribution bar see
[CONTRIBUTING.md](../CONTRIBUTING.md).

## What it does

Takes a `curl` command, replays it against the live API with Playwright (or RestAssured),
infers a JSON Schema contract from the real response, and writes a JUnit 5 test that asserts
status, SLA, required headers, schema conformance, and stable fields.

## Component map

```text
src/main/java/com/api/automation/
  cli/CurlToTestCli.java              entry point: parse -> execute -> generate -> write
  config/TestConfig.java              layered config, env detection, URL rewrite, secrets
  config/SecretProvider.java          secret lookup seam (system properties, then env vars)
  config/Environment.java             dev/staging/prod enum with alias resolution
  http/ApiTransport.java              transport contract: execute(spec) and close()
  http/TransportType.java             PLAYWRIGHT or REST_ASSURED selection
  http/TransportFactory.java          builds the transport named by api.transport
  http/HttpRequestSpec.java           immutable request model with builder and auth
  http/HttpExchange.java              response envelope (status, lowercase headers, body, json, elapsed)
  http/PlaywrightHttpClient.java      Playwright APIRequestContext transport
  http/RestAssuredTransport.java      RestAssured transport
  http/RetryExecutor.java             shared retry policy across transports
  client/BaseApiClient.java           typed get/post/put/patch/delete over a transport
  client/ApiResponse.java             typed response wrapper with convenience accessors
  client/PostsClient.java             resource client built on the base client
  client/UsersClient.java             resource client built on the base client
  auth/AuthStrategy.java              header-producing auth seam
  auth/ApiKeyAuth.java                API key header
  auth/BearerTokenAuth.java           bearer token header
  auth/BasicAuth.java                 basic auth header
  auth/OAuth2ClientCredentialsAuth.java  cached client-credentials token
  auth/AuthStrategies.java            builds an auth strategy from config
  model/Post.java, User.java          typed domain records for client responses
  json/JsonSupport.java               shared Jackson mapper
  logging/HttpLogger.java             correlation ids, redacted and truncated traces
  security/HeaderPolicy.java          skip hop-by-hop, detect sensitive headers, env naming
  security/SecretMasker.java          mask secrets in URLs, headers, and JSON/auth bodies
  contract/JsonSchemaInferrer.java    infer draft-07 schema from a live JSON payload
  contract/JsonContractValidator.java validate a payload against a classpath schema
  parser/CurlParser.java              tokenize curl, extract method/url/headers/body
  model/ParsedCurl.java               parsed request plus derived class/method/path naming
  model/ApiSnapshot.java              live response snapshot passed to the generator
  client/PlaywrightApiClient.java     config + transport + auth wiring for the CLI path
  generator/AssertionPlan.java        value holder for the planned assertions
  generator/AssertionPlanner.java     decides what to assert from a snapshot
  generator/PlaywrightTestGenerator.java  renders the JUnit source and schema file
src/test/java/com/api/automation/
  support/ApiTestBase.java            config/transport lifecycle and assertion helpers
  support/AllureSupport.java          masked request/response Allure attachments
  support/MockApiServer.java          WireMock server for isolated client tests
  data/TestData.java                  datafaker-backed payload factories
  data/TestDataLoader.java            JSON and CSV fixture loaders
  tests/                              curated suite (hand-maintained)
  tests/generated/                    curl-generated suite
  tests/mock/                         WireMock-backed client tests
src/main/resources/env/               dev, staging, prod property overlays
src/test/resources/schemas/           JSON Schema contracts validated at runtime
src/test/resources/data/              JSON and CSV fixtures for data-driven tests
```

## End-to-end flow

```text
curl text
  -> CurlParser.parse            method, url, headers, body, insecure
  -> ParsedCurl                  naming: ClassName, methodName, path, queryParams
  -> TransportFactory / transport execute with retries, correlation id, elapsed ms
  -> HttpExchange / ApiSnapshot  status, headers, rawBody, jsonBody
  -> AssertionPlanner            expected status, headers, JSON assertions
  -> JsonSchemaInferrer          draft-07 schema for the JSON payload
  -> PlaywrightTestGenerator     test source + schema file paths
  -> CurlToTestCli writes        tests/generated/{Class}.java, schemas/{method}-{res}.json
```

At test runtime the same code path is reused: `ApiTestBase` loads `TestConfig`, the
`TransportFactory` resolves the transport named by `api.transport`, and the generated test
calls `execute(...)`, `assertWithinSla(...)`, and `assertJsonSchema(...)`.

## Configuration

Precedence, lowest to highest:

1. Hardcoded defaults in `TestConfig.defaultProperties()`
2. Classpath `env/{env}.properties` under `src/main/resources/env/` (canonical `Environment` aliases like `stage` -> `staging` load first, followed by any exact env file)
3. File `config/{env}.properties` relative to the working directory
4. Environment variables (`API_BASE_URL`, `API_TRANSPORT`, `API_TIMEOUT_MS`,
   `API_IGNORE_HTTPS_ERRORS`, `API_RETRY_COUNT`, `API_RETRY_BACKOFF_MS`, `API_SLA_MS`,
   `API_LOG_BODIES`, `API_LOG_MAX_BODY_CHARS`, `API_AUTH_TYPE`)
5. System properties whose name starts with `api.`

Environment selection order: system property `env`, then `ENV`, then `API_ENV`, else `dev`.

| Key | Default | Purpose |
| --- | --- | --- |
| `api.base.url` | unset | When set, rewrites the recorded host (keeping any base-URL path prefix, recorded path, and query) |
| `api.transport` | playwright | Transport under `http/`: `playwright` or `rest-assured` |
| `api.timeout.ms` | 30000 | Request timeout |
| `api.ignore.https.errors` | false | Skip TLS verification |
| `api.retry.count` | 2 | Extra attempts for idempotent calls |
| `api.retry.backoff.ms` | 200 (`250` in `env/dev.properties`) | Linear backoff base, multiplied by attempt number |
| `api.sla.ms` | 8000 | Upper bound asserted by `assertWithinSla` |
| `api.log.bodies` | true | Log request and response bodies |
| `api.log.max.body.chars` | 4000 | Body log truncation limit |
| `api.auth.type` | none | `none`, `bearer`, `apikey`, `basic`, or `oauth2` |
| `api.auth.header` | X-API-Key | Header name for `apikey` auth |
| `api.auth.value.env` | API_AUTH_VALUE | Secret name holding the API key |
| `api.auth.token.env` | API_TOKEN | Secret name holding the bearer token |
| `api.auth.username` | unset | Username for `basic` auth |
| `api.auth.password.env` | API_PASSWORD | Secret name holding the basic password |
| `api.auth.token.url` | unset | Token endpoint for `oauth2` client credentials |
| `api.auth.client.id.env` | API_CLIENT_ID | Secret name holding the OAuth2 client id |
| `api.auth.client.secret.env` | API_CLIENT_SECRET | Secret name holding the OAuth2 client secret |
| `api.auth.scope` | unset | Optional OAuth2 scope |

Secrets are not part of the property overlay. `TestConfig` resolves them through a
`SecretProvider` (`EnvironmentSecretProvider` reads system properties first, then
environment variables), so `secret(name)` and `optionalSecret(name)` never fall back to
source or config files.

`resolveUrl` behavior:

- Relative path such as `/users/1` or `users/1` is appended to `api.base.url`
- Absolute URL has its scheme and authority replaced by `api.base.url` (preserving any `api.base.url` path prefix), path and query kept
- No base URL means the recorded URL is used unchanged

## Request execution

Every transport delegates to `RetryExecutor`, so `PlaywrightHttpClient` and
`RestAssuredTransport` share one policy. It retries only idempotent methods (`GET`, `HEAD`,
`PUT`, `DELETE`, `OPTIONS`) and only on transient conditions:

- Status `408`, `425`, `429`, or any `5xx`
- A `TimeoutError`, `SocketTimeoutException`, `TimeoutException`, or any exception (or cause) whose message or class name contains "timeout"

Attempts equal `retry.count + 1`, with sleep of `retry.backoff.ms * attempt`. `POST` and
`PATCH` are never retried. Every attempt shares one correlation id.

## Generation rules

Class and file naming, derived from the parsed request:

- Class: `{MethodPascal}{LastMeaningfulPathSegment}ApiTest`
- Test method: `should{Pascal(method)}{Pascal(path)}`
- Schema file: `{method}-{resource-kebab}.json`
- Allure `@Feature`: first path segment

Headers on generation:

- Hop-by-hop headers are dropped: `content-length`, `host`, `connection`,
  `accept-encoding`, `content-encoding`, `transfer-encoding`, `keep-alive`,
  `proxy-connection`
- Sensitive headers become `secret("API_<HEADER>")`, where the env name is the upper-cased
  header with `-` replaced by `_`
- A header is sensitive when it is in the known set (`authorization`, `proxy-authorization`,
  `cookie`, `set-cookie`, `x-api-key`, `api-key`, `x-auth-token`, `x-access-token`,
  `x-csrf-token`) or its name contains `token`, `secret`, or `password`

JSON Schema inference (`JsonSchemaInferrer`):

- Draft-07 output validated at runtime with `SpecVersion.VersionFlag.V7`
- Strings get `minLength: 1`; non-empty arrays get `minItems: 1` and infer `items` from the first element
- Objects list every observed property in `required` and set `additionalProperties: true`
- Bounded to depth 5 and 20 properties per object

Assertion planning (`AssertionPlanner`), capped at 12 assertions and depth 4:

| Kind | Emitted when |
| --- | --- |
| `null` | Value is JSON null or missing |
| `boolean` | Value is a boolean, compared to the live value |
| `number` | Numeric and stable, compared as text to the live value |
| `string` | Textual and stable, compared as text to the live value |
| `notBlank` | Textual, or numeric that looks dynamic |
| `arrayNotEmpty` | Array, plus type check and size greater than zero |
| `arraySize` | Reserved for fixed-size arrays |
| `object` | Object, plus a type check and recursion into up to 6 fields |

A field is treated as dynamic, and asserted only as `notBlank`, when its name is `id`,
`uuid`, or contains `token`, `date`, `time`, `created`, or `updated`, or when its value
matches `^[0-9a-fA-F-]{8,}$`. Non-JSON responses are asserted with a raw-body `contains`
check only when the body is a single line of 80 characters or fewer.

## Test layout and tagging

- `tests/` holds the curated, hand-maintained suite
- `tests/generated/` holds curl-generated tests
- `tests/mock/` holds WireMock-backed client tests that never touch a live host
- Class-level tags: `generated` and `smoke` (for generated tests), or `<JIRA-TICKET>` + `smoke` / `regression` (for multi-case suites); method-level tag: `<TC-ID>` and the lower-cased HTTP method
- All API tests extend `ApiTestBase`, which manages one config and transport per class with
  `@TestInstance(PER_CLASS)` and `@Execution(SAME_THREAD)`
- JUnit execution is deterministic: `junit-platform.properties` defaults every class and
  method to `same_thread`. Class-level concurrency corrupted Surefire's per-class report
  under parallel execution, so concurrency is opt-in per class via `@Execution(CONCURRENT)`

## Transports

`ApiTransport` is the single seam between tests and the wire. `TransportFactory` reads
`api.transport` and returns either `PlaywrightHttpClient` (default) or
`RestAssuredTransport`; both accept the same `HttpRequestSpec`, run the same
`RetryExecutor` policy, and return the same `HttpExchange`. Switching transports is a
config change, not a test rewrite.

`HttpRequestSpec` carries an `AuthStrategy` and merges `effectiveHeaders()` with auth
headers first, then explicit headers, so a test can override a single header without
rebuilding auth.

## Typed clients and domain models

`BaseApiClient` turns a transport plus an auth strategy into a typed resource client:
`get`, `getList`, `post`, `put`, `patch`, `delete`, and a raw `request(method, path, query)`
builder. Responses deserialize through Jackson into `ApiResponse<T>` (status, headers,
typed body, raw JSON, elapsed ms, correlation id, `requireSuccess`). `PostsClient` and
`UsersClient` are thin resource clients; domain `record`s (`Post`, `User`, `Address`,
`Geo`, `Company`) model the payloads. Clients implement `AutoCloseable`, so tests can use
try-with-resources.

## Auth and secrets

`AuthStrategy` produces headers; `AuthStrategies.fromConfig` selects `none`, `bearer`,
`apikey`, `basic`, or `oauth2` from `api.auth.*`. `OAuth2ClientCredentialsAuth` caches the
token until shortly before expiry and is injectable with a `TokenFetcher` and clock for
unit testing. Secrets come from `SecretProvider`, never from config files or source.

## Test data and isolation

- `TestData` builds payloads with datafaker; `TestDataLoader` reads JSON and CSV fixtures
  from `src/test/resources/data/`
- `MockApiServer` wraps a dynamic-port WireMock server; `TestConfig.withOverride` points a
  client at the mock base URL without mutating shared config
- Client tests are parameterized over `TransportType`, so every behavior is asserted
  against both transports

## Reporting

`AllureSupport` attaches a masked request/response markdown pair plus the pretty JSON body
to each exchange. Masking reuses `SecretMasker`, so tokens in URL query parameters, headers,
and bodies never appear in reports. HTTP traces are written to `target/logs/api-tests.log`
with correlation ids.

## Quality gates

- `maven-checkstyle-plugin` runs the ruleset in `config/checkstyle/checkstyle.xml`
- `jacoco-maven-plugin` records line coverage and enforces a bundle minimum
- Both honour `quality.gate.enforce`; `-Pquality` turns enforcement on and sets the line
  coverage floor, so a plain `mvn test` reports while `-Pquality verify` fails the build

## Build and CI

- Maven Enforcer requires JDK 17+ and Maven 3.8+
- `maven-clean-plugin` wipes `target/allure-results` at `initialize`, so every run produces
  a clean report instead of accumulating stale results
- Surefire includes `**/*Test.java`, reruns a failing test once, and sets `env`, the Allure
  results directory, and the Playwright browser-download skip flags as build variables
- Profiles: `smoke` (tag `smoke`), `generated` (tag `generated`), `staging` and `prod` (set
  `env`), `quality` (enforces Checkstyle and JaCoCo)
- `exec-maven-plugin` runs `CurlToTestCli` for `mvn exec:java`
- GitHub Actions runs the dev suite, then the quality gate, and uploads Allure results,
  logs, and the JaCoCo report

## Extension points

- New transport: implement `ApiTransport`, add a `TransportType`, wire it in
  `TransportFactory`
- New auth scheme: implement `AuthStrategy` and add a case in `AuthStrategies.fromConfig`
- New resource client: extend `BaseApiClient`, add a domain record, and add a mock test
- New curl flag: add a case in `CurlParser.parse`
- New sensitive or skipped header: extend the sets in `HeaderPolicy`
- New assertion shape: add a kind in `AssertionPlanner` and a case in
  `PlaywrightTestGenerator.renderAssertion`
- New schema feature: extend `JsonSchemaInferrer.infer`
- New config key: add a getter in `TestConfig` plus an entry in `defaultProperties()` and
  the relevant `env/*.properties`

## Known quirks

- `GetUsersApiTest` exists in both `tests/` (`@Tag("smoke")`) and `tests/generated/` (`@Tag("generated")`, `@Tag("smoke")`) in different packages
- The inferred `required` list contains every observed property, so a legitimately optional
  field will make schema validation fail if the live API later omits it
