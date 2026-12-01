# Playwright Java API Automation

Production-grade API test framework for Java 17: layered transports, typed clients and
domain models, pluggable auth, secret isolation, JSON Schema contracts, deterministic
retries, test-data factories, WireMock isolation, Allure reporting, and enforced CI gates.

Paste a `curl` in any AI chat and the agent replays it, infers a contract, and writes a
JUnit 5 test that asserts the live response.

## Layout

```text
pom.xml                              Maven build, profiles, JaCoCo + Checkstyle gates
.env.example                         documented environment variables
config/checkstyle/checkstyle.xml     ruleset enforced by the quality profile
docs/ARCHITECTURE.md                 components, config precedence, extension points
.github/workflows/api-tests.yml      CI: suite, quality gate, artifact upload
samples/curls/, scripts/from-curl.sh example curls and curl-to-test helper
src/main/java/com/api/automation/
  http/       ApiTransport, TransportType, TransportFactory, HttpRequestSpec,
              HttpExchange, PlaywrightHttpClient, RestAssuredTransport, RetryExecutor
  client/     BaseApiClient, ApiResponse, PostsClient, UsersClient
  model/      Post, User, Address, Geo, Company, ParsedCurl, ApiSnapshot
  auth/       AuthStrategy, ApiKeyAuth, BearerTokenAuth, BasicAuth,
              OAuth2ClientCredentialsAuth, AuthStrategies
  config/     TestConfig, Environment, SecretProvider, EnvironmentSecretProvider
  contract/   JsonSchemaInferrer, JsonContractValidator
  generator/  AssertionPlan, AssertionPlanner, PlaywrightTestGenerator
  parser/     CurlParser
  security/   HeaderPolicy, SecretMasker
  logging/    HttpLogger
  cli/        CurlToTestCli
src/main/resources/
  env/        dev.properties, staging.properties, prod.properties
  application.properties, logback.xml
src/test/java/com/api/automation/
  support/    ApiTestBase, AllureSupport, MockApiServer
  data/       TestData, TestDataLoader
  tests/      curated suite, generated/ (curl), mock/ (WireMock)
src/test/resources/
  schemas/    JSON Schema contracts
  data/       posts.json, users.csv
  junit-platform.properties, allure.properties
```

## Commands

```bash
mvn -q -DskipTests compile            # compile
printf "curl -X GET 'https://jsonplaceholder.typicode.com/posts/1'\n" > tmp/latest.curl
mvn -q exec:java -Dexec.args="--file tmp/latest.curl"   # generate a test from curl
mvn test                              # full suite (deterministic)
mvn -Psmoke test                      # tag: smoke
mvn -Pgenerated test                  # tag: generated
mvn -Pstaging test                    # env overlay
mvn -Dapi.transport=rest-assured test # switch transport
mvn -Pquality verify                  # tests + JaCoCo + Checkstyle gates
```

Allure results land in `target/allure-results`; HTTP traces in `target/logs/api-tests.log`.

## Configuration

`api.transport` selects `playwright` (default) or `rest-assured`; both share one
`ApiTransport` contract, one retry policy, and one set of typed clients. `api.auth.type`
accepts `none`, `bearer`, `apikey`, `basic`, or `oauth2`, with secrets resolved by
`SecretProvider` from system properties then environment variables. Precedence and the
full key table are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md); standard HTTP test-case
checklists are in [docs/BASELINE-TEST-CASES.md](docs/BASELINE-TEST-CASES.md).

## Production controls

- Environment overlays `dev`, `staging`, `prod`, with host rewrite via `API_BASE_URL`
- Idempotent retries on 408/425/429/5xx and timeouts; POST/PATCH are never retried
- JSON Schema contract validation and response SLA assertions
- Correlation IDs plus masked, truncated request/response logging
- WireMock isolation for client tests; datafaker-backed test data
- JaCoCo coverage and Checkstyle gates, enforced by `-Pquality`
- Deterministic JUnit execution; per-class concurrency is opt-in
- Maven Enforcer requires JDK 17+
