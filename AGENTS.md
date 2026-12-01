# Agent instructions

This is a Playwright Java API automation repo.

Whenever the user pastes a `curl` command in chat:

1. Save it to `tmp/latest.curl`
2. Parse it
3. Execute the live API through the configured transport (Playwright by default)
4. Generate `src/test/java/com/api/automation/tests/generated/{Method}{Resource}ApiTest.java`
5. Write `src/test/resources/schemas/{method}-{resource}.json`
6. Add assertions from the live response, including schema and SLA checks
7. Run `mvn -q -Dtest={ClassName} test`, then enforce gates with `mvn -Pquality verify`

Whenever the user shares structured **Input Data** (Jira Ticket / Test Case IDs, a `curl`
command, an Expected Sample Response, and Test Cases to Automate):

1. Follow `.agents/skills/api-test-case-automation/SKILL.md` (and `.ai/instructions.md`)
2. Tag classes/methods with Jira and Test Case IDs (`@Tag`, `@DisplayName`, `@Issue`, `@TmsLink`)
3. Never modify/overwrite existing working tests; isolate stubbed negative tests under `tests/mock/` when needed
4. Run `mvn -q -Dtest={ClassName} test` and `mvn -Pquality verify`

Read `.ai/instructions.md` for the full workflow, `docs/ARCHITECTURE.md` for the
architecture, `docs/BASELINE-TEST-CASES.md` for standard HTTP test cases, and
`CONTRIBUTING.md` for the contribution bar. Do not ask for confirmation when real inputs
are provided.
