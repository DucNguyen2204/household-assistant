# CLAUDE.md

Guidance for Claude Code when working in this repository.

## Project Overview

**Household management platform** for married couples with 1–2 kids. Covers shared finance, chores, family calendar, shopping lists, and household tasks. Two parents share full visibility of all data. Children are parent-managed profiles (no login). Built as a microservices learning project.

See `docs/adr/ADR-001-household-platform.md` for full architecture decisions.

---

## Commands

### Build & Test (Gradle multi-module, run from root)
```bash
# Build everything
./gradlew build

# Per-service builds
./gradlew :common:build
./gradlew :gateway:build
./gradlew :finance-service:build
./gradlew :bank-import-service:build
./gradlew :household-service:build
./gradlew :shopping-service:build
./gradlew :notification-service:build

# Run tests (unit = instant; integration extends BaseIntegrationTest, requires Docker)
./gradlew :finance-service:test
./gradlew :finance-service:test --tests "com.financeassistant.goal.GoalServiceTest"
./gradlew :household-service:test
./gradlew :shopping-service:test
./gradlew :notification-service:test

# Boot run (requires Postgres :5432 and available gRPC port)
./gradlew :gateway:bootRun
./gradlew :finance-service:bootRun
./gradlew :bank-import-service:bootRun
./gradlew :household-service:bootRun
./gradlew :shopping-service:bootRun
./gradlew :notification-service:bootRun
```

### Frontend (`frontend/`)
```bash
npm install
npm run dev              # dev server :3000 — set NEXT_PUBLIC_API_URL in .env.local
npm run build            # static export → out/
npx tsc --noEmit         # typecheck only
```

### Docker
```bash
# Production (all services)
docker compose up --build

# Development (hot-reload)
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

---

## Required Environment Variables

Create `.env` at project root (never commit):
```
JWT_SECRET=<base64, min 32 chars — openssl rand -base64 64>
ANTHROPIC_API_KEY=sk-ant-...
SERVICE_KEY=<random string, min 32 chars>
ENCRYPTION_KEY=<base64 32 bytes — openssl rand -base64 32>
VAPID_PUBLIC_KEY=<generate with web-push library>
VAPID_PRIVATE_KEY=<generate with web-push library>
VAPID_SUBJECT=mailto:you@example.com
```

Dev compose has hardcoded values for all secrets except `ANTHROPIC_API_KEY` (AI chat fails without it) and VAPID keys.

---

## Architecture — Gradle Multi-Module

```
settings.gradle.kts   includes: common, gateway, finance-service, bank-import-service,
                                 household-service, shopping-service, notification-service
build.gradle.kts      shared plugin versions (apply false), Java 21 toolchain in subprojects {}

common/               plain Java lib — ApiResponse<T>, gRPC proto stubs         (no Spring)
gateway/              Spring Cloud Gateway — JWT auth, routing                   :8080
finance-service/      accounts, transactions, budgets, goals, analytics, AI      :8081 REST / :9091 gRPC
bank-import-service/  email scan, PDF parse, bank import                         :8082
household-service/    household identity, chores, family calendar                :8083
shopping-service/     shopping lists, household tasks                            :8084
notification-service/ in-app inbox (SSE), browser push (VAPID)                  :8085
frontend/             Next.js 15 static export                                   :3000
```

**Module dependency rules:**
- `common` — no Spring, no deps on other modules
- `finance-service`, `bank-import-service`, `household-service`, `shopping-service`, `notification-service` — depend on `:common`
- `gateway` — depends on NOTHING from this project (prevents grpc-netty conflict with Spring Cloud Gateway)

---

## Multi-User Auth Model

**JWT claims:** `{ sub: userId, householdId: uuid, role: "PARENT" }`

**Gateway** validates JWT, then injects three headers into every downstream request:
- `X-User-Id: <uuid>`
- `X-Household-Id: <uuid>`
- `X-User-Role: PARENT`

All downstream services trust these headers without re-validating the JWT. Controllers declare:
```java
@RequestHeader("X-User-Id") UUID userId,
@RequestHeader("X-Household-Id") UUID householdId
```

`householdId` is null during onboarding (user exists but no household yet) — services return 403 until household is created. Re-login is required after joining/creating a household (refreshes token claims).

**Service-to-service auth:** HTTP calls to `notification-service /internal/**` carry `X-Service-Key` header (same `SERVICE_KEY` env var used by gRPC). Invalid key → 401.

---

## Gateway (`gateway/`)

Spring Cloud Gateway (reactive). `JwtAuthGatewayFilter` validates JWT, extracts `sub` / `householdId` / `role`, injects three headers. Short-circuits on `OPTIONS` (preflight). Auth routes (`/api/v1/auth/**`) are unauthenticated. `RouteConfig` maps:
- `/api/v1/finance/**`, `/api/v1/accounts/**`, `/api/v1/budgets/**`, `/api/v1/goals/**`, `/api/v1/analytics/**`, `/api/v1/ai/**`, `/api/v1/bank-import/**` → `finance-service`
- `/api/v1/household/**`, `/api/v1/chores/**`, `/api/v1/calendar/**` → `household-service`
- `/api/v1/shopping/**`, `/api/v1/tasks/**` → `shopping-service`
- `/api/v1/notifications/**` → `notification-service`

**CORS:** `CorsWebFilter` at `@Order(-200)`. Downstream services must NOT have their own CORS config (duplicate headers).

---

## Finance Service (`finance-service/`)

**Package:** `com.financeassistant`

**Data scope:** All entities carry `household_id`. Transactions also carry `user_id` (who paid — attribution only, not access control). Any PARENT in the household sees all financial data.

**HTTP responses:** `ApiResponse<T>` (from `common`). Controllers return `ResponseEntity<ApiResponse<T>>`. `GlobalExceptionHandler` maps typed exceptions to status codes.

**Auth:** Trusts `X-User-Id` + `X-Household-Id` headers. `SecurityConfig` permits all routes. `AuthService`/`JwtService` still exist for login token issuance — now embed `householdId` + `role` in claims.

**gRPC server (:9091):** `FinanceGrpcServiceImpl` → `TransactionImportService.BatchImport`. Validates `service_key`, runs merge/upsert, fires `TransactionChangedEvent`. Failures → `import_failure_logs`. Stubs from `common/src/main/proto/transaction_import.proto`.

**Event-driven budget recalculation:** `TransactionService` publishes `TransactionChangedEvent`. `BudgetSpendListener` recalculates `BudgetPeriod.spentAmount` from scratch on each event.

**Transaction sources:** `MANUAL | QUICK_ENTRY | BANK_IMPORT | MERGED`. Merge logic: match `(householdId, date, amount)` on MANUAL/QUICK_ENTRY → `source=MERGED` + `importReference`.

**Analytics:** `EXTRACT(YEAR/MONTH FROM date)` in JPQL returns `Double` (Hibernate 6 + PostgreSQL). Cast: `((Number) row[0]).intValue()`.

**AI chat:** `AiService` → Anthropic `/v1/messages` with `"stream": true` via WebFlux `WebClient`. `content_block_delta` SSE piped to `SseEmitter`. `ContextBuilderService` serialises household financial snapshot into system prompt.

**Scheduled jobs:** `@EnableScheduling` on main class.
- `RecurringTransactionJob` — `0 0 1 * * *`
- `RecommendationGenerationJob` — `0 5 1 * * *`
- `BillDueReminderJob` — `0 0 8 * * *` — scans bills due in 3 days → `POST /internal/notify` to notification-service

**Database:** PostgreSQL 16, Flyway `src/main/resources/db/migration/`. Schema progression:
- `V1__init.sql` — full original schema
- `V5__bank_import_support.sql` — `source`, `import_reference` on transactions; `import_failure_logs`
- `V6__household_support.sql` — adds `household_id` to accounts, transactions, budgets, goals, recommendations
- `R__backfill_household_ids.sql` — backfills existing users: creates one household per user, sets PARENT role

---

## Bank Import Service (`bank-import-service/`)

**Package:** `com.financeassistant.bankimport`

Owns `email_configs` and `statement_imports` tables in `bank_import` schema. Trusts `X-User-Id` + `X-Household-Id` headers.

**Flow:** `StatementImportService` → `EmailScannerService` (Jakarta Mail IMAPS, Gmail App Password) → PDF bytes → `ParserRegistry` → `TpBankStatementParser` (PDFBox) → `List<RawStatementRow>` → gRPC `BatchImportRequest` (includes `household_id`) → `finance-service:9091`. Result saved to `statement_imports` with status `SUCCESS | PARTIAL | FAILED`.

**Encryption:** Gmail App Passwords AES-256-GCM via `AesEncryptionUtil`. Key from `ENCRYPTION_KEY` (base64, 32 bytes). Random IV per encryption.

**Parser extensibility:** `StatementParser` interface + `ParserRegistry` (case-insensitive by `bankName()`). Currently only `TpBankStatementParser`.

**Scheduled job:** `StatementImportJob` at `0 0 2 1 * *` — fans out over enabled `EmailConfig` rows.

**gRPC client:** `@GrpcClient("finance-service")` → `TransactionImportServiceBlockingStub`. Config in `application.yml` under `grpc.client.finance-service`.

---

## Household Service (`household-service/`)

**Package:** `com.financeassistant.household`

**Package structure (enforce module boundaries — one package per subdomain):**
```
identity/    — household CRUD, invite flow (invite_code), member management
chore/       — chore library, assignments, completion log, points engine
schedule/    — calendar events, recurrence (ical4j), attendee management
```

**Household identity:**
- `POST /api/v1/household` — create household, creator becomes PARENT
- `POST /api/v1/household/invite` — generate invite_code
- `POST /api/v1/household/join/{code}` — join household, become PARENT; triggers token refresh on client
- Child profiles: `POST /api/v1/household/children` — parent-managed, no login; returns `childProfileId`

**Chores:**
- Chore library: title, description, frequency (`DAILY|WEEKLY|MONTHLY|ONE_OFF`), points value
- Assignments: assignee_type `MEMBER|CHILD`, assignee_id, due_date
- Completion: `POST /api/v1/chores/assignments/{id}/complete` — logs timestamp + completedByUserId
- Points: child `points_balance` incremented on chore completion

**Calendar:**
- Event types: `APPOINTMENT | KIDS_ACTIVITY | FAMILY | REMINDER`
- Recurrence via iCal4j RRULE string (e.g. `FREQ=WEEKLY;BYDAY=MO,WE`)
- Attendees: `attendee_member_ids UUID[]` + `attendee_child_ids UUID[]`

**Scheduled jobs:**
- `ChoreOverdueJob` — `0 0 7 * * *` — finds overdue assignments → `POST /internal/notify`
- `EventReminderJob` — `0 0 * * * *` (hourly) — finds events in next 24h/1h → `POST /internal/notify`

**Database:** `household` schema, Flyway in `src/main/resources/db/migration/`.

---

## Shopping Service (`shopping-service/`)

**Package:** `com.financeassistant.shopping`

**Package structure:**
```
list/    — shopping lists + items (checklist)
task/    — one-off household tasks (assignable, due date, completion)
```

**Shopping lists:**
- Household-scoped lists; multiple lists per household (e.g. "Weekly Groceries", "Hardware Store")
- Items: name, quantity, unit, checked, sort_order
- `PATCH /api/v1/shopping/lists/{listId}/items/{itemId}/check` — atomic check/uncheck

**Household tasks:**
- One-off tasks distinct from recurring chores
- Optional assignee (`assigned_to_user_id`), optional due date
- `POST /api/v1/tasks/{id}/complete`

On task assignment: calls `POST /internal/notify` to notification-service.

**Database:** `shopping` schema, Flyway in `src/main/resources/db/migration/`.

---

## Notification Service (`notification-service/`)

**Package:** `com.financeassistant.notification`

**Package structure:**
```
inbox/    — notification persistence, mark-read, SSE stream
push/     — VAPID Web Push, subscription management
internal/ — /internal/notify endpoint (service-to-service only)
```

**In-app inbox (SSE):**
- `GET /api/v1/notifications/stream` — SSE endpoint; one emitter per user, kept alive
- `GET /api/v1/notifications` — paginated inbox
- `PATCH /api/v1/notifications/{id}/read` / `PATCH /api/v1/notifications/read-all`
- New notification rows trigger SSE push to connected user emitters

**Browser push (VAPID):**
- `POST /api/v1/notifications/push/subscribe` — stores `{ endpoint, p256dh, auth }` per user
- `DELETE /api/v1/notifications/push/subscribe` — unsubscribe
- `GET /api/v1/notifications/push/vapid-public-key` — returns VAPID public key for SW registration
- Web Push fired async via `nl.martijndwars:web-push` library after inbox write

**Internal API (service-to-service):**
- `POST /internal/notify` — authenticated by `X-Service-Key` header
- Body: `{ householdId, recipientUserIds[], type, title, body, dataJson }`
- Writes to `notifications` table, fires SSE to connected users, queues Web Push

**Notification types:** `CHORE_OVERDUE | BILL_DUE | EVENT_REMINDER_24H | EVENT_REMINDER_1H | BUDGET_80PCT | BUDGET_100PCT | TASK_ASSIGNED | HOUSEHOLD_JOINED`

**Database:** `notification` schema, Flyway in `src/main/resources/db/migration/`.

---

## Common (`common/`)

Plain Java library (no Spring):
- `com.financeassistant.common.model.ApiResponse<T>`
- `com.financeassistant.common.grpc.*` — generated stubs from `transaction_import.proto`

Proto: `common/src/main/proto/transaction_import.proto`. Build: `com.google.protobuf` Gradle plugin + `protoc-gen-grpc-java` → `build/generated/`.

---

## Frontend — Next.js 15 App Router

**Static export** (`output: 'export'`). All protected pages are `"use client"`. Tokens in `localStorage`.

**Route groups:**
```
(auth)/         login, register, household/setup, household/join/[code]
(protected)/
  dashboard/                  today: chores due, upcoming events, spend summary
  finance/
    transactions, budgets, goals, analytics, accounts, ai-chat
  household/
    members/                  adults + child profiles
    chores/                   chore board (TODO | DONE today), chore library
  schedule/
    calendar/                 month/week view, event detail, recurrence
  shopping/
    lists/[id]                checklist view
    tasks/                    task board
  notifications/              inbox
  settings/
    household, profile, notifications (push opt-in / VAPID subscription)
```

**API client:** `src/lib/api/client.ts` — Axios + queue-based 401 → refresh → retry interceptor.

**SSE:** AI chat (`src/lib/api/chat.ts`) and notification stream (`src/lib/api/notifications.ts`) use native `fetch` — Axios does not support streaming.

**Service Worker:** `public/sw.js` handles `push` events for Web Push notifications. Registered on notification settings opt-in.

**nginx:** `proxy_buffering off` for all SSE routes. Proxies `/api/` → `gateway:8080`.

**Data fetching:** TanStack Query v5. Keys: `['resource']` or `['resource', id/params]`.

**State:** `AuthContext` (`useReducer`), rehydrated from `localStorage`. Includes `householdId` and `role` from decoded JWT.

---

## Database Schema Map

| Schema | Owner service | Flyway baseline |
|---|---|---|
| `finance` (default) | finance-service | V1__init.sql |
| `bank_import` | bank-import-service | separate baseline |
| `household` | household-service | V1__init.sql |
| `shopping` | shopping-service | V1__init.sql |
| `notification` | notification-service | V1__init.sql |

All services connect to the same PostgreSQL instance but own distinct schemas. Cross-schema queries are not allowed — services communicate via HTTP or gRPC only.

---

## Inter-Service Communication

```
bank-import-service ──gRPC BatchImport (service_key)──▶ finance-service :9091

finance-service      ──HTTP POST /internal/notify (X-Service-Key)──▶ notification-service
household-service    ──HTTP POST /internal/notify (X-Service-Key)──▶ notification-service
shopping-service     ──HTTP POST /internal/notify (X-Service-Key)──▶ notification-service

notification-service ──SSE /api/v1/notifications/stream──▶ frontend (per user)
notification-service ──Web Push (VAPID)──▶ browser service worker
```

---

## Scheduled Jobs Summary

| Service | Job | Cron |
|---|---|---|
| finance-service | RecurringTransactionJob | `0 0 1 * * *` |
| finance-service | RecommendationGenerationJob | `0 5 1 * * *` |
| finance-service | BillDueReminderJob | `0 0 8 * * *` |
| household-service | ChoreOverdueJob | `0 0 7 * * *` |
| household-service | EventReminderJob | `0 0 * * * *` |
| bank-import-service | StatementImportJob | `0 0 2 1 * *` |

---

## Implementation Phases

**Phase 1 — Foundation** (unblocks all other phases)
1. household-service scaffold + household CRUD + invite flow
2. JWT upgrade: embed `householdId` + `role`; gateway injects `X-Household-Id` + `X-User-Role`
3. finance-service V6 migration: add `household_id`, backfill, update all queries/filters

**Phase 2 — Chores & Calendar**
4. Chore library + assignments + completion + points engine
5. Calendar events + recurrence (ical4j)
6. ChoreOverdueJob + EventReminderJob

**Phase 3 — Notifications**
7. notification-service scaffold + SSE inbox
8. VAPID Web Push + service worker in frontend
9. Wire all event triggers (household, finance, shopping → notification-service)

**Phase 4 — Shopping & Tasks**
10. shopping-service scaffold + shopping lists + checklist
11. Household tasks board

**Phase 5 — Dashboard & Polish**
12. Dashboard aggregation (today's chores, upcoming events, recent spend)
13. Child profiles UI + points display
14. Settings: push opt-in, household member management
