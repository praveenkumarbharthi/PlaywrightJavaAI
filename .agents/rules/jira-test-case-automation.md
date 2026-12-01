# Generic Playwright-Java API Automation Rule

Whenever the user pastes structured **Input Data** containing **Jira Ticket / Test Case IDs**, a **cURL Request**, an **Expected Sample Response**, and **Test Cases to Automate** (or asks to generate baseline API tests):

1. If placeholders (`[PASTE...]`, `[e.g., ...]`) are still unfilled, ask only for the missing inputs; once real Input Data is provided, proceed immediately without asking for confirmation.
2. Follow `.agents/skills/api-test-case-automation/SKILL.md` end-to-end (and consult `.agents/skills/api-test-case-automation/references/baseline-api-test-cases.md` for standard method-level positive, negative, auth, contract, and retry test cases).
3. Always inspect the repository's existing Playwright `APIRequestContext`, base classes, config/secret readers, POJOs/models, helpers, reporting (Allure/Extent), and test runner (JUnit/TestNG) before writing code.
4. Implement safely with zero regression:
   - Reuse existing framework classes and helpers; never modify/delete working tests or core framework files unless strictly required for additive registration.
   - Never hard-code secrets or credentials; bind sensitive headers/tokens to the project's environment/secret mechanism.
   - Tag every test class and method clearly with the Jira Ticket ID and Test Case ID using the repository's annotation convention.
5. Compile and run the newly added test(s) plus the project's verification/lint checks, and report the exact files created and observed results.
