---
name: api-test-case-automation
description: >-
  Automate a full set of Playwright-Java API test cases when the user provides structured
  Input Data containing Jira Ticket / Test Case IDs, a cURL request, an expected sample
  JSON response, and a list of positive/negative test cases to automate. Also consults
  the baseline HTTP test-case matrix when standard method coverage is requested.
---

# Playwright-Java API Test Case Automation (Portable SDET Skill)

Follow this workflow whenever the user pastes structured **Input Data** (`Jira Ticket / Test Case IDs`, `cURL Request`, `Expected Sample Response`, and `Test Cases to Automate`). Adapt strictly to the target repository's existing architecture rather than assuming fixed package or class names.

## Phase 1: Analyze Existing Framework First (Mandatory)

Before creating or editing any file, inspect the target repository to map its real conventions:

1. **Build Tool, Java Version & Test Runner:**
   - Check `pom.xml` or `build.gradle*` for Java version, Maven/Gradle profiles, checkstyle/spotless/lint gates, and test runner (`JUnit 5` vs `TestNG`).
   - Check the assertion library in use (AssertJ, JUnit `Assertions`, TestNG `Assert`, Hamcrest) and JSON library (Jackson, Gson, org.json).
2. **Playwright `APIRequestContext`, Base URLs & Auth/Headers:**
   - Locate where `Playwright` and `APIRequestContext` are initialized, configured (base URL, timeouts, ignore-HTTPS-errors, headers), shared, and closed (base test class, factory/manager, ThreadLocal, or client wrapper).
   - Locate how environment configs and secrets are loaded (`System.getenv`, `System.getProperty`, `.properties`, `.yaml`, `.env`, vault/secret providers).
3. **Endpoints, POJOs/Models, Builders & Test Data:**
   - Find endpoint constants/enums/route classes, POJOs/Java `record`s/DTOs, payload builders or test-data factories (e.g., Datafaker), and resource fixtures (`.json`, `.csv`, `.yaml`, schema files).
4. **Assertions, Schema Validation, Logging & Reporting:**
   - Identify existing response wrapper/assertion helpers (status, SLA/latency, headers, JSON schema validators) and logging/masking utilities.
   - Identify reporting setup (`Allure` annotations/attachments, `ExtentReports`, or SLF4J/Log4j2/Logback).
5. **Naming, Tagging & Mocking Conventions:**
   - Inspect 2-3 existing API test classes to match package structure, class/method naming, and Jira/Test Case ID tags/annotations (`@Tag`, `@DisplayName`, `@Issue`, `@TmsLink`, TestNG `groups`/`description`, or custom annotations).
   - Check if a mock/stub server (e.g., WireMock, MockWebServer) is available for isolated negative or error tests when the live host cannot reproduce them.

## Phase 2: Parse Input Data & Sanitize Secrets

1. **Placeholder Guard:** If `Input Data` still contains unfilled template placeholders (e.g., `[PASTE YOUR CURL COMMAND HERE]`, `[e.g., PROJ-123 / TC-01, TC-02]`), stop and ask the user for the missing values. Once real inputs are present, do **not** ask for confirmation.
2. **Parse the cURL Command:**
   - Extract HTTP method (default `GET` without body, `POST` when `-d`/`--data*` is present; honor `-X`, `-G`, `-I`), full URL + query string, headers (`-H`/`--header`), cookies (`-b`/`--cookie`), basic auth (`-u`/`--user`), and body (`-d`, `--data`, `--data-raw`, `--data-binary`, `--data-ascii`, handling escaped `\"` and `$'...'`).
   - Drop hop-by-hop transport headers: `Host`, `Content-Length`, `Connection`, `Accept-Encoding`, `Content-Encoding`, `Transfer-Encoding`, `Keep-Alive`, `Proxy-Connection`.
3. **Protect Secrets:** Never hard-code tokens, API keys, passwords, cookies, or auth credentials in Java code, fixtures, logs, or chat responses. Map sensitive headers (`Authorization`, `Cookie`, `X-Api-Key`, `*token*`, `*secret*`, `*password*`) to the target project's secret/environment-variable lookup mechanism.
4. **Baseline Test-Case Expansion:** If the user asks for standard/baseline coverage alongside their cases, or leaves expected status/assertions open, consult [baseline-api-test-cases.md](./references/baseline-api-test-cases.md).

## Phase 3: Plan Before Coding

Briefly state the exact plan before editing:
- Exact file(s) to create or additively update (endpoints, POJOs/models, test data/schemas, test class).
- Which existing base class, `APIRequestContext` wrapper, config reader, assertion helper, and reporter will be reused.
- Contract source: live 2xx JSON response (preferred if the target API is reachable and credentials are available) or the supplied **Expected Sample Response** (when offline or for negative contracts).
- Target for negative/validation tests: live/staging host when it deterministically enforces validation, or the project's mock server / isolated negative suite if the target is a read-only/mock external host or unreachable.

## Phase 4: Implement Safely (Zero Regression)

1. **Zero Regression Rule:**
   - Reuse existing base classes, request wrappers, POJOs, builders, config readers, and helpers—do **not** duplicate existing framework utilities.
   - Do **not** modify or delete existing working tests, shared configuration files, or core framework internals unless strictly required for additive registration (e.g., adding a new endpoint constant or model class).
   - Never overwrite an existing test class or schema file; disambiguate names using the resource and Jira ID if a class for the same endpoint already exists.
2. **Tag Every Class & Test Method Clearly:**
   - **JUnit 5:** Class-level `@Tag("<JIRA-ID>")` + suite tag (`"smoke"` / `"regression"`) + `@DisplayName`; method-level `@Test`, `@Tag("<TC-ID>")`, `@Tag("<http-method>")`, `@DisplayName("<TC-ID> - <description>")`. Add Allure `@Epic`, `@Feature`, `@Story`, `@Issue("<JIRA-ID>")`, `@TmsLink("<TC-ID>")` if Allure is in the project dependencies.
   - **TestNG:** `@Test(groups = {"<JIRA-ID>", "<TC-ID>", ...}, description = "<TC-ID> - <description>")`, plus Allure/Extent annotations matching the repo's pattern.
3. **Assertions & Payload Hygiene:**
   - Preserve exact request body bytes (avoid unintended trailing `\n` from multi-line text blocks when single-line JSON works).
   - **Positive cases (`2xx`):** Assert HTTP status, response SLA/timing (if supported by repo), `Content-Type` header when returned, JSON schema/contract validation, and stable response fields. Assert dynamic fields (`id`, `uuid`, `token`, timestamps, created/updated dates) as non-blank/non-null rather than brittle exact values.
   - **Negative cases (`4xx`/`5xx`):** Assert exact expected status code, response timing, and expected error code/field/message without asserting overly fragile prose.
4. **Code Style:** Match the repository's `.editorconfig`, formatting, import rules (no star/unused imports), and linter/Checkstyle configuration.

## Phase 5: Verify

1. Compile and execute the newly created test class(es) using the project's build command (e.g., `mvn test -Dtest=<NewTestClass>` or `./gradlew test --tests <NewTestClass>`).
2. If a live run fails solely because a response field is volatile across calls, relax only that assertion (e.g., `isNotBlank()`) and re-run.
3. Run the project's full test suite / quality verification command (e.g., `mvn test` / `mvn verify` / `./gradlew check`) to confirm zero regressions and linter/coverage compliance.
4. Report:
   - Exact files created or updated (with clickable paths)
   - Tests executed and observed pass/fail/skipped counts
   - Whether live execution ran against the real host or used the supplied sample / mock server (redacting any secrets)

## Bundled References & Templates

- Baseline HTTP test cases matrix (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `HEAD`, `OPTIONS`, cross-cutting): [baseline-api-test-cases.md](./references/baseline-api-test-cases.md)
- Copy-paste prompt input template: [input-template.md](./resources/input-template.md)
- Portable root `AGENTS.md` template for any Playwright-Java project: [portable-AGENTS.md](./resources/portable-AGENTS.md)
