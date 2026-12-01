# Agent Instructions — Playwright-Java API Automation

Whenever the user shares structured **Input Data** (Jira Ticket / Test Case IDs, a `curl`
command, an Expected Sample Response, and Test Cases to Automate):

1. Follow `.agents/skills/api-test-case-automation/SKILL.md`
2. Use `.agents/skills/api-test-case-automation/references/baseline-api-test-cases.md` when standard HTTP positive/negative/edge cases are requested
3. Inspect the repository's existing `APIRequestContext`, base test classes, POJOs/models, config/secret readers, reporting, and test runner (`JUnit`/`TestNG`) **before** writing code
4. Reuse existing utilities; never modify or break existing working tests or core framework internals
5. Never hard-code tokens or secrets; map credentials to environment/config lookups
6. Tag every test class and method with the Jira Ticket ID and Test Case ID using the repository's annotation convention
7. Compile and run the new tests (and project verification checks) before reporting done; do not ask for confirmation when real inputs are provided
