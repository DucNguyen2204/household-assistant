# Household Management Platform — Development Plan

## Project Brief

| | |
|---|---|
| **Problem** | No unified tool for a household to manage shared finances, chores, and family schedule together — couples rely on separate apps that don't talk to each other |
| **Goal** | Household management platform covering finance, chores, family calendar, shopping lists, and notifications — purpose-built for couples with 1–2 young children |
| **Stack** | Java 21 + Spring Boot 3.3 · Gradle multi-module · Spring Cloud Gateway · gRPC · PostgreSQL 16 · Next.js 15 + Tailwind · Claude API · VAPID Web Push |
| **Scope** | Finance (transactions, budgets, goals, analytics, AI chat, bank import) · Chores (library, assignments, points for kids) · Calendar (events, recurrence) · Shopping lists · Household tasks · In-app SSE inbox · Browser push notifications · Multi-user household with parent-managed child profiles |
| **Non-Goals** | Bank sync (Plaid), mobile app, private per-user spending pockets, child login accounts, currency conversion, tax reporting, service discovery (Eureka), circuit breaker (Resilience4j) |
| **Success metrics** | All 7 backend services functional; <300ms p95 API latency on household endpoints; 80%+ test coverage; runs via `docker compose up`; push notifications delivered end-to-end |

## Constraints (decided)

| Decision | Choice |
|---|---|
| Team / timeline | Solo dev, learning-focused |
| Target users | Married couple (2 parents) + 1–2 young children |
| Data visibility | Fully shared — all PARENT members see all household data |
| Child accounts | Parent-managed profiles only (`child_profiles` table); no login |
| Data ingestion | Manual entry + quick entry + bank statement email import |
| Auth | JWT with `{ sub: userId, householdId, role: "PARENT" }` · Validated at gateway · `X-User-Id`, `X-Household-Id`, `X-User-Role` injected downstream |
| Deployment | Docker Compose local / self-hosted |
| Architecture | Gradle multi-module microservices: `common`, `gateway`, `finance-service`, `bank-import-service`, `household-service`, `shopping-service`, `notification-service` |
| Service-to-service | gRPC (bank-import → finance) · HTTP `POST /internal/notify` with `X-Service-Key` (all services → notification-service) |
| Notification delivery | In-app SSE inbox + VAPID browser push (Web Push API) |
| Inter-service events | Synchronous HTTP fan-out to notification-service (no Kafka — household scale is 2 users) |
| Accounts | Multi-account per household; net worth computed from ledger |
| Currency | VND hardcoded; schema has `currency VARCHAR(3)` for future expansion |
| DB | Single Postgres; `finance`, `bank_import`, `household`, `shopping`, `notification` schemas |
| ADR | Full architecture decisions in `docs/adr/ADR-001-household-platform.md` |

## Tech Stack

| Layer | Choice |
|---|---|
| Runtime | Java 21 (LTS) |
| Framework | Spring Boot 3.3 (multi-module) |
| Build | Gradle (Kotlin DSL) multi-module |
| Gateway | Spring Cloud Gateway 2023.0.3 |
| Service-to-service | gRPC 1.65 (bank-import → finance) · HTTP (all services → notification-service) |
| Proto | `common/src/main/proto/transaction_import.proto` |
| Auth | JWT (jjwt 0.12) issued by finance-service; validated at gateway |
| ORM | Spring Data JPA + Hibernate |
| Migrations | Flyway (separate baseline per service schema) |
| PDF parsing | Apache PDFBox 3.0.2 |
| Email | Jakarta Mail (angus-mail 2.0.3) — IMAPS/Gmail App Password |
| Encryption | AES-256-GCM (random IV) — `javax.crypto` |
| Calendar recurrence | ical4j (RRULE parsing/expansion) |
| Web Push | `nl.martijndwars:web-push` (VAPID) |
| AI | Anthropic API (SSE streaming via WebFlux WebClient) |
| Testing | JUnit 5 + Mockito + Testcontainers |
| Frontend | Next.js 15 (App Router) + TypeScript + Tailwind + Recharts |
| Containerization | Docker + Docker Compose |

## Database Schema

### `finance` schema (finance-service)
```
users               id, email, password_hash, display_name, currency, created_at, updated_at
accounts            id, household_id, user_id(owner), name, type, initial_balance, currency
categories          id, household_id(nullable=system), name, type, color, icon, is_system
transactions        id, household_id, user_id(paid_by), account_id, category_id, amount, type, description,
                    transaction_date, is_recurring, recurrence_rule, tags[], notes, currency,
                    source(MANUAL|QUICK_ENTRY|BANK_IMPORT|MERGED), import_reference(UNIQUE nullable)
budgets             id, household_id, category_id, monthly_limit, alert_threshold_pct, type
budget_periods      id, budget_id, year, month, spent_amount  UNIQUE(budget_id, year, month)
goals               id, household_id, name, description, target_amount, current_amount, target_date
goal_contributions  id, goal_id, transaction_id(nullable), amount, contributed_at
recommendations     id, household_id, type, title, body, severity, dismissed_at, generated_at, expires_at, metadata(JSONB)
ai_conversations    id, household_id, user_id, messages(JSONB), created_at, updated_at
import_failure_logs id, household_id, user_id, import_reference, bank_name, amount, transaction_date, description, reason, failed_at
```
*V6 migration adds `household_id` to all entities. `user_id` on transactions = "paid by" attribution only.*

### `bank_import` schema (bank-import-service)
```
email_configs       id, household_id, user_id, bank_name, email_address, app_password(AES-encrypted),
                    subject_pattern, imap_host, imap_port, enabled
statement_imports   id, household_id, user_id, email_config_id, account_number, period_start, period_end,
                    imported_at, status(PENDING|SUCCESS|FAILED|PARTIAL), transaction_count, imported_count, merged_count, error_message
```

### `household` schema (household-service)
```
households          id, name, invite_code VARCHAR(8) UNIQUE, created_at
household_members   household_id, user_id, role(PARENT), display_name, avatar_url, joined_at  PK(household_id, user_id)
child_profiles      id, household_id, name, birth_date, avatar_url, points_balance INT DEFAULT 0

chores              id, household_id, title, description, frequency(DAILY|WEEKLY|MONTHLY|ONE_OFF), points INT, active BOOLEAN
chore_assignments   id, chore_id, household_id, assignee_type(MEMBER|CHILD), assignee_id, due_date, completed_at, completed_by_user_id

calendar_events     id, household_id, created_by_user_id, title, type(APPOINTMENT|KIDS_ACTIVITY|FAMILY|REMINDER),
                    start_at, end_at, recurrence_rule(iCal RRULE), attendee_member_ids UUID[], attendee_child_ids UUID[],
                    location, notes
```

### `shopping` schema (shopping-service)
```
shopping_lists      id, household_id, name, created_by, archived BOOLEAN, created_at
shopping_items      id, list_id, name, quantity, unit, checked BOOLEAN, checked_by, checked_at, sort_order
household_tasks     id, household_id, title, description, assigned_to_user_id, due_date, completed_at, completed_by_user_id, created_by
```

### `notification` schema (notification-service)
```
notifications       id, household_id, recipient_user_id, type, title, body, data_json(JSONB), read_at, created_at
push_subscriptions  id, user_id UNIQUE, endpoint TEXT, p256dh TEXT, auth TEXT, created_at, updated_at
```

**Net worth formula:** `account.balance = initial_balance + SUM(INCOME) - SUM(EXPENSE)` — never a stored column.

## REST API Surface

All requests via `gateway:8080`. JWT validated, headers injected.

```
Auth
  POST /auth/register
  POST /auth/login
  POST /auth/refresh

Transactions
  GET    /transactions             ?page&size&category&type&from&to&search
  POST   /transactions
  PUT    /transactions/{id}
  DELETE /transactions/{id}
  POST   /transactions/quick
  POST   /transactions/quick/parse  "35k grab" → { amount, suggestedCategory }

Categories
  GET/POST/PUT/DELETE /categories

Budgets
  GET/POST/PUT/DELETE /budgets
  GET /budgets/status

Analytics
  GET /analytics/summary  GET /analytics/trends  GET /analytics/breakdown
  GET /analytics/comparison  GET /analytics/net-worth

Goals
  GET/POST/PUT/DELETE /goals
  POST /goals/{id}/contribute
  GET  /goals/{id}/plan

Recommendations
  GET  /recommendations
  POST /recommendations/{id}/dismiss
  GET  /recommendations/cash-flow

Dashboard
  GET /dashboard

AI
  POST /ai/chat    (SSE stream)
  GET  /ai/history

Email Configs  [bank-import-service]
  GET/POST/PUT/DELETE /email-configs

Bank Imports  [bank-import-service]
  GET  /bank-imports
  POST /bank-imports/trigger
  POST /bank-imports/trigger/{configId}

Household  [household-service]
  POST /household                           create household
  GET  /household                           current household + members
  POST /household/invite                    generate invite_code
  POST /household/join/{code}              join household
  GET/POST/PUT/DELETE /household/children  child profiles

Chores  [household-service]
  GET/POST/PUT/DELETE /chores              chore library
  GET/POST /chores/assignments             assign chore
  POST /chores/assignments/{id}/complete   log completion

Calendar  [household-service]
  GET/POST/PUT/DELETE /calendar/events

Shopping  [shopping-service]
  GET/POST/DELETE /shopping/lists
  GET/POST/PUT/DELETE /shopping/lists/{id}/items
  PATCH /shopping/lists/{id}/items/{itemId}/check

Tasks  [shopping-service]
  GET/POST/PUT/DELETE /tasks
  POST /tasks/{id}/complete

Notifications  [notification-service]
  GET  /notifications                paginated inbox
  GET  /notifications/stream         SSE — real-time push
  PATCH /notifications/{id}/read
  PATCH /notifications/read-all
  GET  /notifications/push/vapid-public-key
  POST /notifications/push/subscribe
  DELETE /notifications/push/subscribe
```

### Internal (service-to-service only, X-Service-Key required)
```
POST /internal/notify    (notification-service)
  Body: { householdId, recipientUserIds[], type, title, body, dataJson }
```

### gRPC (internal)
```
finance-service:9091
  TransactionImportService.BatchImport(BatchImportRequest) → BatchImportResponse
```

## Notification Event Types

| Type | Source | Trigger | Recipients |
|---|---|---|---|
| `CHORE_OVERDUE` | household-service | Daily 07:00 job | Chore assignee |
| `EVENT_REMINDER_24H` | household-service | Hourly job | Event attendees |
| `EVENT_REMINDER_1H` | household-service | Hourly job | Event attendees |
| `BILL_DUE` | finance-service | Daily 08:00 job | All PARENT members |
| `BUDGET_80PCT` | finance-service | On transaction | All PARENT members |
| `BUDGET_100PCT` | finance-service | On transaction | All PARENT members |
| `TASK_ASSIGNED` | shopping-service | On assignment | Assignee |
| `HOUSEHOLD_JOINED` | household-service | On join | Inviter |

## Scheduled Jobs

| Service | Job | Cron |
|---|---|---|
| finance-service | RecurringTransactionJob | `0 0 1 * * *` |
| finance-service | RecommendationGenerationJob | `0 5 1 * * *` |
| finance-service | BillDueReminderJob | `0 0 8 * * *` |
| household-service | ChoreOverdueJob | `0 0 7 * * *` |
| household-service | EventReminderJob | `0 0 * * * *` |
| bank-import-service | StatementImportJob | `0 0 2 1 * *` |

## Risk Register

| Risk | P | I | Score | Response |
|---|---|---|---|---|
| VAPID + Next.js static export — SW registration complexity | 2 | 3 | **6** | Mitigate: validate early in Phase 3; use `next-pwa` if manual SW proves brittle |
| V6 finance migration backfill — FK constraint fails for users without household | 2 | 3 | **6** | Mitigate: repeatable migration wrapped in transaction; create household before FK update |
| JWT stale after household join (householdId null → 403) | 2 | 3 | **6** | Mitigate: client detects 403 on null householdId, forces re-login |
| household-service monolith creep (3 subdomains in one service) | 2 | 2 | 4 | Mitigate: package-private Java visibility; one package owns each DB table |
| SSE emitter leak on disconnect | 2 | 2 | 4 | Mitigate: `onCompletion` / `onTimeout` callbacks remove from emitter map |
| iCal RRULE edge cases (DST, UNTIL vs COUNT) | 1 | 2 | 2 | Accept: use ical4j — do not hand-roll recurrence |
| Claude API latency spikes | 2 | 3 | **6** | Mitigate: SSE streaming; 30s timeout |
| Recommendation rules producing noisy alerts | 2 | 3 | **6** | Mitigate: dismiss endpoint; severity tiers; cap at 5 active per household |

---

## Completed Sprints (historical record)

### Sprint 0 — Foundation ✅ (weeks 1–2)
| ID | Story | Points | Status |
|---|---|---|---|
| S0-1 | Monorepo scaffold + Docker Compose | 2 | ✅ |
| S0-2 | Gradle project + Spring Boot bootstrap | 2 | ✅ |
| S0-3 | Flyway migrations (V1 schema + V2 seed categories) | 2 | ✅ |
| S0-4 | Shared layer: ApiResponse, exceptions, SecurityConfig, WebConfig | 5 | ✅ |
| S0-5 | Auth module: JWT register / login / refresh | 5 | ✅ |
| S0-6 | Testcontainers base + auth tests (19 test cases) | 3 | ✅ |

### Sprint 1 — Transactions + Quick Entry ✅ (weeks 3–4)
| ID | Story | Points | Status |
|---|---|---|---|
| S1-1 | `transactions` + `accounts` entities, repositories, V3 migration | 2 | ✅ |
| S1-2 | Full transaction CRUD + pagination, filtering | 5 | ✅ |
| S1-3 | Quick entry endpoint (smart defaults) | 3 | ✅ |
| S1-4 | Shorthand parser: "35k grab" → `{amount, suggestedCategory}` | 3 | ✅ |
| S1-5 | Categories CRUD (system defaults + user custom) | 3 | ✅ |
| S1-6 | Recurring transactions: `@Scheduled` daily, idempotency via `recurrence_key` | 5 | ✅ |

### Sprint 2 — Budgeting ✅ (weeks 5–6)
| ID | Story | Points | Status |
|---|---|---|---|
| S2-1 | `budgets` + `budget_periods` entities + repositories | 2 | ✅ |
| S2-2 | Budget CRUD; auto-create period on first spend | 5 | ✅ |
| S2-3 | `GET /budgets/status` — spend %, alert flag per category | 3 | ✅ |
| S2-4 | `TransactionChangedEvent` + `BudgetSpendListener` (recalculate from scratch) | 5 | ✅ |
| S2-5 | `alertFired` computed when `spentPercent >= alertThresholdPct` | 2 | ✅ |

### Sprint 3 — Analytics ✅ (weeks 7–8)
| ID | Story | Points | Status |
|---|---|---|---|
| S3-1 | Monthly summary: net income, total expense, savings rate | 3 | ✅ |
| S3-2 | Category breakdown (pie chart data) | 3 | ✅ |
| S3-3 | Spending trend: 6-month rolling income/expense | 3 | ✅ |
| S3-4 | MoM comparison: delta per category | 5 | ✅ |
| S3-5 | Net worth over time: computed from account ledger | 5 | ✅ |
| S3-6 | Dashboard aggregate endpoint | 3 | ✅ |

### Sprint 4 — Recommendations Engine ✅ (weeks 9–10)
| ID | Story | Points | Status |
|---|---|---|---|
| S4-1 | `recommendations` migration + entity + repository | 2 | ✅ |
| S4-2 | `RecommendationRule` interface + `RecommendationEngine` | 3 | ✅ |
| S4-3 | Rules: `HighSpendRatioRule`, `SavingsRateLowRule`, `SpendingSpikeRule` | 5 | ✅ |
| S4-4 | Rules: `CashFlowRiskRule`, `IncomeConcentrationRule`, `BudgetApproachingRule` | 5 | ✅ |
| S4-5 | `GET /recommendations` + dismiss + cash-flow projection | 3 | ✅ |
| S4-6 | `@Scheduled` daily generation + on-demand trigger | 2 | ✅ |

### Sprint 5 — Savings Goals ✅ (weeks 11–12)
| ID | Story | Points | Status |
|---|---|---|---|
| S5-1 | `goals` + `goal_contributions` entities + migration | 2 | ✅ |
| S5-2 | Goals CRUD | 3 | ✅ |
| S5-3 | Contribution endpoint | 3 | ✅ |
| S5-4 | Monthly save calculator | 2 | ✅ |
| S5-5 | Goal progress shape: `{ current, target, pct, monthlyNeeded, onTrack }` | 2 | ✅ |
| S5-6 | `GoalBehindRule` | 3 | ✅ |
| S5-7 | `ContextBuilderService`: financial snapshot → AI prompt | 5 | ✅ |

### Sprint 6 — AI Assistant ✅ (weeks 13–14)
| ID | Story | Points | Status |
|---|---|---|---|
| S6-1 | `ai_conversations` migration | 1 | ✅ |
| S6-2 | `AiService`: Anthropic SDK + SSE via `SseEmitter` | 5 | ✅ |
| S6-3 | `POST /ai/chat` SSE endpoint; persist conversation history | 5 | ✅ |
| S6-4 | AI-powered recommendations (`AI_*` types) | 8 | ✅ |
| S6-5 | Wire AI recommendations into `GET /recommendations` | 3 | ✅ |
| S6-6 | Dashboard: surface top 3 AI insights | 2 | ✅ |

### Sprint 7 — Microservices + Bank Import ✅ (weeks 15–22)
| ID | Story | Points | Status |
|---|---|---|---|
| S7-1 | Gradle multi-module root | 2 | ✅ |
| S7-2 | `common/` module: ApiResponse, proto, protobuf plugin | 3 | ✅ |
| S7-3 | `gateway/`: `JwtAuthGatewayFilter`, `RouteConfig` | 5 | ✅ |
| S7-4 | finance-service: remove JwtAuthFilter, update controllers | 5 | ✅ |
| S7-5 | gRPC server: `FinanceGrpcServiceImpl`, V5 migration | 5 | ✅ |
| S7-6 | `TransactionRepository`: `findMergeCandidate`, `existsByImportReference` | 3 | ✅ |
| S7-7 | `AesEncryptionUtil` + tests | 3 | ✅ |
| S7-8 | `EmailConfig` CRUD + controller | 5 | ✅ |
| S7-9 | `TpBankStatementParser` (PDFBox) | 5 | ✅ |
| S7-10 | `ParserRegistry` + `StatementParser` interface | 2 | ✅ |
| S7-11 | `EmailScannerService` (Jakarta Mail IMAPS) | 5 | ✅ |
| S7-12 | `StatementImportService` orchestration + gRPC client | 5 | ✅ |
| S7-13 | `StatementImportJob` (`@Scheduled`) | 2 | ✅ |
| S7-14 | `BankImportController` | 3 | ✅ |
| S7-15 | Docker Compose (5 services), dev compose, nginx | 3 | ✅ |

---

## Upcoming: Household Platform Expansion

### Phase 1 — Foundation (JWT upgrade + household identity + finance migration)

| ID | Story | Points |
|---|---|---|
| P1-1 | JWT upgrade: embed `householdId` + `role`; gateway injects `X-Household-Id` + `X-User-Role` | 5 |
| P1-2 | `household-service` Gradle module scaffold: Spring Boot, Flyway, SecurityConfig, health check | 3 |
| P1-3 | Household CRUD: create, get, invite_code generation | 5 |
| P1-4 | Household join flow: `POST /household/join/{code}` → member inserted → 200 (client re-logins) | 3 |
| P1-5 | Child profiles CRUD: `POST /household/children`, GET, PUT, DELETE | 3 |
| P1-6 | finance-service V6 migration: add `household_id` to all entities; `R__backfill_household_ids.sql` | 5 |
| P1-7 | Update all finance-service queries/filters to scope by `household_id` | 5 |
| P1-8 | Update gateway `RouteConfig` to add household/shopping/notification routes | 2 |
| **Total** | | **31** |

### Phase 2 — Chores & Calendar

| ID | Story | Points |
|---|---|---|
| P2-1 | Chore library CRUD (`chores` table, frequency enum, points) | 3 |
| P2-2 | Chore assignments: assign to MEMBER or CHILD, set due_date | 3 |
| P2-3 | Chore completion: `POST /chores/assignments/{id}/complete`; increment child points_balance | 3 |
| P2-4 | `ChoreOverdueJob`: daily scan → `POST /internal/notify` | 3 |
| P2-5 | Calendar events CRUD with ical4j RRULE recurrence support | 8 |
| P2-6 | `EventReminderJob`: hourly scan (T-24h, T-1h) → `POST /internal/notify` | 3 |
| P2-7 | `BillDueReminderJob` in finance-service: scan recurring bills → `POST /internal/notify` | 3 |
| **Total** | | **26** |

### Phase 3 — Notifications (SSE + VAPID)

| ID | Story | Points |
|---|---|---|
| P3-1 | `notification-service` Gradle module scaffold | 3 |
| P3-2 | `notifications` table + `POST /internal/notify` endpoint (`X-Service-Key` auth) | 5 |
| P3-3 | SSE stream: `GET /notifications/stream` — emitter per user, broadcast on new row | 5 |
| P3-4 | Inbox API: `GET /notifications`, mark-read, mark-all-read | 3 |
| P3-5 | VAPID key generation; `push_subscriptions` table; `POST /push/subscribe` | 3 |
| P3-6 | Web Push dispatch: `nl.martijndwars:web-push` fires on notification write | 5 |
| P3-7 | Frontend: notification bell + SSE subscription + inbox drawer | 5 |
| P3-8 | Frontend: service worker (`public/sw.js`); push opt-in on settings page | 5 |
| P3-9 | Wire all event triggers: household-service, finance-service, shopping-service → notification-service | 3 |
| **Total** | | **37** |

### Phase 4 — Shopping & Tasks

| ID | Story | Points |
|---|---|---|
| P4-1 | `shopping-service` Gradle module scaffold | 3 |
| P4-2 | Shopping lists CRUD + household scope | 3 |
| P4-3 | Shopping items: add, check/uncheck, sort_order | 3 |
| P4-4 | Household tasks CRUD + optional assignee + due date | 3 |
| P4-5 | Task completion + notify assignee via notification-service | 3 |
| P4-6 | Frontend: shopping list checklist view | 3 |
| P4-7 | Frontend: tasks board (open / done) | 3 |
| **Total** | | **21** |

### Phase 5 — Dashboard & Polish

| ID | Story | Points |
|---|---|---|
| P5-1 | Dashboard aggregate: today's chores, upcoming events (7 days), recent 5 transactions | 5 |
| P5-2 | Chore board UI: TODO / DONE today columns; mark complete | 5 |
| P5-3 | Calendar UI: month/week view + event detail + recurrence display | 8 |
| P5-4 | Child profiles UI: points balance, chore history per child | 3 |
| P5-5 | Household settings: manage members, child profiles, invite link | 3 |
| P5-6 | Frontend: bank import UI (email configs page, trigger, import history) | 5 |
| P5-7 | Finance queries: update `ContextBuilderService` to use `household_id` for AI chat context | 3 |
| **Total** | | **32** |
