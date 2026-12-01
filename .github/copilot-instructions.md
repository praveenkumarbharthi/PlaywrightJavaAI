# Copilot / Claude / ChatGPT instructions

This repository is a production Playwright Java API automation project. It uses a layered
transport (Playwright by default, RestAssured via `api.transport=rest-assured`), typed
clients, pluggable auth, JSON Schema contracts, and enforced Checkstyle/JaCoCo gates
(`mvn -Pquality verify`).

If the user pastes a curl command, follow `.ai/instructions.md` exactly. If the user also provides Jira Ticket / Test Case IDs, an Expected Sample Response, and Test Cases to Automate, follow `.agents/skills/api-test-case-automation/SKILL.md` as well:

1. Treat the curl (and any supplied sample response / test cases) as the source of truth.
2. Call the live API through the configured transport when reachable.
3. Write a JUnit Playwright test plus JSON schema contract (using `MockApiServer` under `tests/mock/` for stubbed negative cases when needed) and tag methods with Jira/TC IDs.
4. Keep secrets in environment variables.
5. Run the generated test and `mvn -Pquality verify`.

See `docs/ARCHITECTURE.md` for the architecture and `CONTRIBUTING.md` for the contribution
bar. Do not ask whether to create a test once real inputs are provided. Create it, execute it, and report the result.
