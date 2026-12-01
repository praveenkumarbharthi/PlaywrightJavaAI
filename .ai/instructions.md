# Curl-to-Playwright API Test Workflow

When the user pastes a `curl` command in chat, do not ask for extra details. Generate a production-grade Playwright Java API test from that curl, execute the live API, infer a JSON schema contract, and add response assertions from the real payload.

## Trigger

Any user message that contains a `curl` command, including multiline copy-paste from Chrome, Postman, or Insomnia.

If the user also provides **Jira Ticket / Test Case IDs**, an **Expected Sample Response**, and a list of **Test Cases to Automate**, additionally follow `.agents/skills/api-test-case-automation/SKILL.md` for multi-case generation, Jira/TC tagging (`@Tag`, `@Issue`, `@TmsLink`, `@DisplayName`), sample-response schema fallback, and WireMock-backed negative case handling.

## Required steps

1. Save the raw curl to `tmp/latest.curl`.
2. Parse method, URL, headers, query params, and body.
3. Execute the same request against the live API through the configured transport
   (`PlaywrightHttpClient` by default, `RestAssuredTransport` when `api.transport=rest-assured`).
4. Capture status, headers, body, elapsed time, and correlation id.
5. Generate a JUnit 5 test under `src/test/java/com/api/automation/tests/generated/`.
6. Infer and write a JSON Schema under `src/test/resources/schemas/`.
7. Add assertions from the live response:
   - status code equals the live status
   - response is within configured SLA
   - content-type is present when returned
   - JSON payload validates against the inferred schema
   - IDs, tokens, timestamps, UUIDs, and faker/mock names: assert not blank
   - arrays: assert type and not empty
   - never hard-code secrets; use `secret("API_AUTHORIZATION")` and similar env names
8. Compile and run the generated test.
9. If the test fails because a field is volatile, relax that assertion and rerun.

## Test template

- Package: `com.api.automation.tests.generated`
- Extend: `com.api.automation.support.ApiTestBase`
- Class name: `{Method}{Resource}ApiTest`
- Use `HttpRequestSpec` and `execute()`
- Annotate with `@Tag("generated")`, `@Tag("smoke")`, Allure `@Epic` / `@Feature` / `@Story`
- Assert with AssertJ plus `assertJsonSchema` and `assertWithinSla`

## Commands

```bash
mvn -q exec:java -Dexec.args="--file tmp/latest.curl"
mvn -q -Dtest=GetUsersApiTest test
mvn -q test
mvn -q -Pquality verify
```

## Rules

- Never commit secrets. Redact tokens in chat output.
- Skip hop-by-hop headers: `Host`, `Content-Length`, `Connection`, `Accept-Encoding`.
- Prefer live response contracts over guessed JSON.
- Do not stop at generating code. Run the API and the test.
- If the API is unreachable, still generate the request test and report that live validation was skipped.
- Before reporting done, run `mvn -Pquality verify`; Checkstyle and JaCoCo gates must pass.

## Framework reference

- Layered transports, typed clients, auth, config precedence: [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md)
- Baseline HTTP test case matrix (`GET`/`POST`/`PUT`/`PATCH`/`DELETE`/`HEAD`/`OPTIONS`): [docs/BASELINE-TEST-CASES.md](../docs/BASELINE-TEST-CASES.md)
- Contribution bar and full command list: [CONTRIBUTING.md](../CONTRIBUTING.md)
- When behavior can be verified without a live host, add a typed-client test with
  `MockApiServer` under `tests/mock/` instead of a generated test
