# Baseline API Test Cases Catalog

Generic baseline HTTP API test-case matrix for REST / JSON APIs tested with Playwright-Java (JUnit 5 or TestNG). Use this catalog as a checklist when expanding structured Jira + cURL inputs or designing complete positive, contract, negative, security, and resilience test suites.

---

## 1. `GET` — Single Resource (`GET /resources/{id}`)

*Idempotent & safe: safe to retry on transient network/5xx errors.*

| Category | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| Positive (Happy Path) | Valid existing resource identifier | `200 OK` | Status `200`, within SLA, `Content-Type` matches (e.g. `application/json`), schema valid, returned `id` matches requested ID, mandatory fields non-blank |
| Negative (Not Found) | Well-formed non-existent ID (e.g., `99999999` or random UUID) | `404 Not Found` | Status `404`, within SLA, standard error object/code present if returned |
| Negative (Invalid ID) | Malformed ID format (e.g., non-numeric/invalid UUID) | `400 Bad Request` (or `404`) | Status `400`/`404`, within SLA, validation error details |
| Auth (Unauthenticated) | Missing or invalid/expired credentials | `401 Unauthorized` | Status `401`, no sensitive stack trace or token leaked |
| Authz (Forbidden) | Authenticated user lacking permission / tenant scope | `403 Forbidden` | Status `403`, resource data not exposed |

---

## 2. `GET` — Collection / Search (`GET /resources` or `GET /resources?filter=...`)

*Idempotent & safe.*

| Category | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| Positive (List) | Default collection retrieval | `200 OK` | Status `200`, within SLA, `Content-Type`, JSON array type, item schema valid |
| Positive (Filtered) | Valid query filter (e.g., `?status=ACTIVE&userId=1`) | `200 OK` | Status `200`, every returned element satisfies filter criteria |
| Positive (Pagination) | Valid `page` / `limit` / `offset` parameters | `200 OK` | Status `200`, returned item count `<= limit`, pagination metadata valid if present |
| Boundary (Empty Result) | Valid filter matching zero records | `200 OK` | Status `200`, response is an empty JSON array `[]` (ensure schema allows `[]`) |
| Negative (Bad Query) | Invalid query parameter type or negative/oversized limit | `400 Bad Request` | Status `400`, validation error identifies invalid parameter |

---

## 3. `POST` — Create Resource / Action (`POST /resources`)

*Non-idempotent: must **not** be automatically retried on 5xx/timeout to avoid duplicate creation.*

| Category | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| Positive (Full Payload) | Valid payload with all fields | `201 Created` (or `200 OK` / `202 Accepted` per contract) | Exact expected status, within SLA, `Content-Type`, schema valid, generated `id` / `Location` non-blank, echoed fields match request |
| Positive (Minimal Payload) | Valid payload with only mandatory fields | `201 Created` / `200 OK` | Status matches contract, server defaults populated, schema valid |
| Negative (Missing Field) | Mandatory field omitted or `null` (e.g., missing `email`) | `400 Bad Request` (or `422 Unprocessable Entity`) | Status `400`/`422`, error payload references missing field name |
| Negative (Invalid Format) | Invalid data type/format/bounds (bad email, wrong type, empty string, max length exceeded) | `400` / `422` | Status `400`/`422`, validation error message present |
| Negative (Malformed Body) | Empty body or invalid JSON syntax | `400 Bad Request` | Status `400`, clean error response (no raw stack trace) |
| Negative (Media Type) | Missing or unsupported `Content-Type` (e.g., `text/plain`) | `415 Unsupported Media Type` | Status `415` |
| Negative (Duplicate) | Unique key / natural identifier already exists | `409 Conflict` (or `422`) | Status `409`/`422`, conflict error details |
| Auth / Authz | Missing/invalid auth (`401`) or insufficient role (`403`) | `401` / `403` | Resource is not created |

---

## 4. `PUT` — Full Replace / Upsert (`PUT /resources/{id}`)

*Idempotent: repeating the same request yields the same server state.*

| Category | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| Positive (Replace) | Valid full replacement payload for existing ID | `200 OK` (or `204 No Content`) | Status matches contract, within SLA, updated fields persisted (response or follow-up `GET`), schema valid |
| Positive (Upsert) | Valid payload for client-assigned new ID (if API supports upsert) | `201 Created` or `200 OK` | Resource created and retrievable |
| Positive (Idempotency) | Execute identical `PUT` request twice | `200` / `204` on both calls | Resulting resource state is identical without duplicates |
| Negative (Missing Field) | Mandatory field omitted in full replacement payload | `400` / `422` | Status `400`/`422`, error details |
| Negative (Not Found) | Target ID does not exist (when upsert is disallowed) | `404 Not Found` | Status `404` |
| Negative (Precondition) | Stale `ETag` / `If-Match` / optimistic lock version mismatch | `412 Precondition Failed` or `409 Conflict` | Status `412`/`409` |

---

## 5. `PATCH` — Partial Update (`PATCH /resources/{id}`)

*Non-idempotent in general (depends on patch operation); avoid blind retries.*

| Category | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| Positive (Partial) | Update a single mutable field | `200 OK` (or `204 No Content`) | Status matches contract, target field updated, untouched fields remain unchanged, schema valid |
| Negative (Invalid Value) | Invalid field value/type or invalid JSON Patch operation | `400` / `422` | Status `400`/`422`, error describes invalid field |
| Negative (Immutable Field) | Attempt to modify read-only field (e.g., `id`, `createdAt`) | `400` / `403` / `409` (or ignored per spec) | Matches API contract; immutable field unchanged |
| Negative (Not Found) | Non-existent resource ID | `404 Not Found` | Status `404` |

---

## 6. `DELETE` — Remove Resource (`DELETE /resources/{id}`)

*Idempotent at the HTTP level.*

| Category | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| Positive (Delete) | Existing deletable resource ID | `204 No Content` or `200 OK` (or `202 Accepted`) | Status matches contract; empty body on `204`; follow-up `GET` returns `404` on stateful APIs |
| Negative (Not Found) | Non-existent or already-deleted resource ID | `404 Not Found` (or `204` if strictly idempotent) | Matches API specification |
| Negative (Conflict) | Resource has active child/dependent references | `409 Conflict` | Status `409`, dependency conflict message |
| Auth / Authz | Unauthenticated (`401`) or non-owner (`403`) | `401` / `403` | Resource remains intact |

---

## 7. `HEAD` & `OPTIONS`

*Idempotent & safe.*

| Method | Scenario | Expected Status | What to Assert |
| --- | --- | --- | --- |
| `HEAD` | Existing resource metadata check | `200 OK` (or `204`) | Status matches `GET`, response body is empty, headers (`Content-Type`, `Content-Length`, `ETag`) present |
| `HEAD` | Missing resource | `404 Not Found` | Status `404`, empty body |
| `OPTIONS` | Route capabilities / CORS preflight | `200 OK` or `204 No Content` | `Allow` or `Access-Control-Allow-Methods` / `Access-Control-Allow-Origin` header present |

---

## 8. Cross-Cutting Baseline Test Cases (Apply to Every API)

1. **Method & Content Guards:**
   - Unsupported HTTP method on valid path -> `405 Method Not Allowed` (`Allow` header present).
   - Unacceptable `Accept` header (when strict) -> `406 Not Acceptable`.
2. **Contract & Schema Conformance:**
   - Validate JSON responses against Draft-07/OpenAPI schema; check volatile fields (`id`, `uuid`, `token`, timestamps) with non-blank/format checks instead of hard-coded literals.
3. **Performance / SLA:**
   - Assert response elapsed time stays within the project's configured SLA threshold.
4. **Rate Limiting & Resilience:**
   - `429 Too Many Requests` (check `Retry-After` if returned) and `5xx` (`500`, `502`, `503`, `504`) transient retry behavior only for idempotent methods (`GET`, `HEAD`, `PUT`, `DELETE`, `OPTIONS`), never for `POST`/`PATCH`.
5. **Security & Secret Hygiene:**
   - Never commit or hard-code tokens, passwords, cookies, or API keys in source code, test data, logs, or test reports; verify logs and attachments redact credentials (`Authorization`, `X-Api-Key`, `Cookie`, query tokens, JSON secret fields).
