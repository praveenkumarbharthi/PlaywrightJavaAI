# Contributing

## Local setup

1. Install JDK 17+ and Maven 3.8+.
2. Copy `.env.example` values into your shell. Do not commit secrets.
3. Run `mvn test`.

## Adding an API test

Preferred path: paste a curl in chat. The generator writes:

- `src/test/java/com/api/automation/tests/generated/{Method}{Resource}ApiTest.java`
- `src/test/resources/schemas/{method}-{resource}.json`

Hand-written tests belong in `src/test/java/com/api/automation/tests/` and must:

- extend `ApiTestBase`
- use `HttpRequestSpec` and `execute()`, or a typed client (`PostsClient`, `UsersClient`)
- assert status, SLA, and JSON schema (see [docs/BASELINE-TEST-CASES.md](docs/BASELINE-TEST-CASES.md) for per-verb checklists)
- read secrets with `secret("API_AUTHORIZATION")`, never hard-code tokens

Behavior that can be verified without a live host belongs in
`src/test/java/com/api/automation/tests/mock/`, using `MockApiServer` (WireMock) and
`TestConfig.withOverride` to point a typed client at the mock base URL. Parameterize over
`TransportType` so both transports stay covered.

## Commands

```bash
# Unit plus API suite
mvn test

# Smoke only
mvn -Psmoke test

# Generated tests only
mvn -Pgenerated test

# Staging host override
mvn -Pstaging -Dapi.base.url=https://staging.example.test test

# RestAssured transport instead of Playwright
mvn -Dapi.transport=rest-assured test

# Full build with Checkstyle and JaCoCo gates enforced
mvn -Pquality verify
```

## Review bar

- No secrets in source, logs, or Allure attachments
- Assertions check contract and stable fields, not volatile values
- `mvn -Pquality verify` passes locally before review
- New live tests must pass locally before review
