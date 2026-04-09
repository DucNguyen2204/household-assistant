# Finance Assistant — Codemap

## Root
- `settings.gradle.kts` — Gradle multi-module root; includes: `common`, `gateway`, `finance-service`, `bank-import-service`
- `build.gradle.kts` — shared plugin versions (`apply false`); sets group, Java 21 toolchain for all subprojects
- `docker-compose.yml` — prod: postgres, gateway, finance-service, bank-import-service, frontend
- `docker-compose.dev.yml` — dev overrides: hot-reload volumes, hardcoded dev secrets, debug port 5005
- `.env.example` — required env vars: JWT_SECRET, ANTHROPIC_API_KEY, SERVICE_KEY, ENCRYPTION_KEY

## common/
Plain Java library — no Spring. Depended on by all other modules.
- `build.gradle.kts` — protobuf plugin, grpc-stub, grpc-protobuf, protobuf-java
- `src/main/proto/transaction_import.proto` — defines `TransactionImportService.BatchImport` RPC
- `src/main/java/com/financeassistant/common/model/ApiResponse.java` — `record ApiResponse<T>(T data, String error, Map meta)`

**Generated (not committed):** `build/generated/source/proto/main/` — Java + gRPC stubs in `com.financeassistant.common.grpc`

## gateway/
Spring Cloud Gateway (reactive). Public entry point on `:8080`.
- `build.gradle.kts` — spring-cloud-starter-gateway, spring-security, jjwt
- `Dockerfile` — multi-stage; build context = project root; runs `./gradlew :gateway:bootJar`
- `src/main/resources/application.yml` — `services.finance.url`, `services.bank-import.url`, `jwt.secret`

### Java packages (`src/main/java/com/financeassistant/gateway/`)
| Package | Contents |
|---|---|
| `.` | `GatewayApplication.java` |
| `filter` | `JwtAuthGatewayFilter` — validates JWT, extracts `sub` claim, injects `X-User-Id` header; rejects with 401 on missing/invalid/expired/non-access token |
| `config` | `RouteConfig` — 13 route definitions mapping `/api/v1/**` to finance-service or bank-import-service; `SecurityConfig` — permits all (JWT handled by filter) |

### Tests (`src/test/java/com/financeassistant/gateway/`)
| File | Cases |
|---|---|
| `filter/JwtAuthGatewayFilterTest.java` | 6 unit — valid token, missing header, bad prefix, expired, wrong type, tampered signature |

## finance-service/
Spring Boot `:8081` (REST) + `:9091` (gRPC server). All manual-entry features + token issuance.
- `build.gradle.kts` — depends on `:common`; adds `net.devh:grpc-server-spring-boot-starter:3.1.0`
- `Dockerfile` — multi-stage; build context = project root; runs `./gradlew :finance-service:bootJar`
- `src/main/resources/application.yml` — port 8081, grpc.server.port 9091, service.key
- `src/main/resources/db/migration/` — Flyway migrations (finance schema / public in dev)
  - `V1__init.sql` — full schema: users, accounts, categories, transactions, budgets, budget_periods, goals, goal_contributions, recommendations, ai_conversations
  - `V2__seed_categories.sql` — 16 system categories
  - `V3__add_recurrence_key.sql` — `recurrence_key VARCHAR(150)` + partial unique index on transactions
  - `V4__recommendations.sql` — `recommendations` table with severity enum check
  - `V5__bank_import_support.sql` — adds `source VARCHAR(20)`, `import_reference VARCHAR(60) UNIQUE` to transactions; creates `import_failure_logs` table

### Java packages (`src/main/java/com/financeassistant/`)
| Package | Contents |
|---|---|
| `.` | `FinanceAssistantApplication.java` (`@EnableScheduling`) |
| `user` | `User.java` (entity + UserDetails), `UserRepository.java` |
| `auth` | `AuthController`, `AuthService`, `JwtService` — issues tokens on login; **no JwtAuthFilter** (removed; auth is at gateway) |
| `auth/dto` | `RegisterRequest`, `LoginRequest`, `RefreshRequest`, `AuthResponse` |
| `account` | `Account.java`, `AccountType.java`, `AccountRepository`, `AccountService`, `AccountController` |
| `account/dto` | `AccountResponse`, `CreateAccountRequest` |
| `category` | `Category.java`, `CategoryType.java`, `CategoryRepository`, `CategoryService`, `CategoryController` |
| `category/dto` | `CategoryResponse`, `CreateCategoryRequest`, `UpdateCategoryRequest` |
| `transaction` | `Transaction.java`, `TransactionType.java`, `TransactionSource.java`, `TransactionRepository`, `TransactionSpecification`, `TransactionService`, `TransactionController` |
| `transaction/dto` | `TransactionResponse` (includes `source`, `importReference`), `CreateTransactionRequest`, `UpdateTransactionRequest`, `QuickEntryRequest`, `ParseRequest`, `ParseResponse` |
| `transaction/quick` | `CategoryKeywordMatcher` — parses "35k grab" → amount + suggestedCategory |
| `transaction/recurring` | `RecurringTransactionJob` — `@Scheduled` daily at 01:00; idempotency via `recurrence_key` |
| `transaction/event` | `TransactionChangedEvent` — published after create/update/delete; triggers budget recalculation |
| `budget` | `Budget.java`, `BudgetPeriod.java`, `BudgetType.java`, `BudgetRepository`, `BudgetPeriodRepository`, `BudgetService`, `BudgetController`, `BudgetSpendListener` |
| `budget/dto` | `BudgetResponse`, `CreateBudgetRequest`, `UpdateBudgetRequest`, `BudgetStatusResponse` |
| `analytics` | `AnalyticsService`, `AnalyticsController` |
| `analytics/dto` | `MonthlySummaryResponse`, `CategorySlice`, `CategoryBreakdownResponse`, `TrendPoint`, `SpendingTrendResponse`, `CategoryDelta`, `MonthComparisonResponse`, `NetWorthPoint`, `NetWorthResponse` |
| `recommendation` | `Recommendation.java`, `RecommendationSeverity.java`, `RecommendationRepository`, `RecommendationRule` (interface), `RecommendationEngine`, `RecommendationController`, `RecommendationGenerationJob` |
| `recommendation/dto` | `RecommendationResponse` |
| `recommendation/rules` | `HighSpendRatioRule`, `SavingsRateLowRule`, `SpendingSpikeRule`, `CashFlowRiskRule`, `IncomeConcentrationRule`, `BudgetApproachingRule`, `GoalBehindRule` |
| `goal` | `Goal.java`, `GoalContribution.java`, `GoalRepository`, `GoalContributionRepository`, `GoalService`, `GoalController` |
| `goal/dto` | `CreateGoalRequest`, `UpdateGoalRequest`, `ContributeRequest`, `GoalProgressResponse` |
| `context` | `ContextBuilderService` — serializes user financial snapshot → AI system prompt |
| `ai` | `AiConversation.java`, `AiConversationRepository`, `AiConfig` (WebClient bean), `AiService` (SSE streaming), `AiController` |
| `ai/dto` | `ChatRequest`, `ConversationSummary` |
| `dashboard` | `DashboardService`, `DashboardController` |
| `dashboard/dto` | `DashboardResponse` — aggregates summary, budgets, transactions, recommendations, goals |
| `grpc` | `FinanceGrpcServiceImpl` (`@GrpcService`) — `BatchImport`: validates service key, merge-or-insert rows, fires `TransactionChangedEvent`, logs failures; `ImportFailureLog` (entity); `ImportFailureLogRepository` |
| `shared/config` | `SecurityConfig` (permits all — gateway is auth boundary), `WebConfig` (CORS) |
| `shared/exception` | `GlobalExceptionHandler`, `ResourceNotFoundException`, `DuplicateResourceException`, `UnauthorizedException` |

**Auth pattern:** all controllers use `@RequestHeader("X-User-Id") UUID userId` — injected by gateway, never validated locally.

### Tests (`src/test/java/com/financeassistant/`)
| File | Type | Cases |
|---|---|---|
| `BaseIntegrationTest.java` | Testcontainers base | — |
| `auth/AuthControllerTest.java` | `@SpringBootTest` | 7 |
| `auth/AuthServiceTest.java` | Mockito unit | 6 |
| `auth/JwtServiceTest.java` | Unit | 6 |
| `account/AccountServiceTest.java` | Mockito unit | 5 |
| `account/AccountControllerTest.java` | `@SpringBootTest` | 4 |
| `category/CategoryServiceTest.java` | Mockito unit | 7 |
| `category/CategoryControllerTest.java` | `@SpringBootTest` | 4 |
| `transaction/TransactionControllerTest.java` | `@SpringBootTest` | 6 |
| `transaction/quick/CategoryKeywordMatcherTest.java` | Mockito unit | 6 |
| `transaction/recurring/RecurringTransactionJobTest.java` | Mockito unit | 6 |
| `transaction/TransactionRepositoryMergeCandidateTest.java` | `@DataJpaTest` (Docker) | 6 |
| `budget/BudgetServiceTest.java` | Mockito unit | 7 |
| `budget/BudgetSpendListenerTest.java` | Mockito unit | 2 |
| `budget/BudgetControllerTest.java` | `@SpringBootTest` | 5 |
| `analytics/AnalyticsServiceTest.java` | Mockito unit | 5 |
| `recommendation/RecommendationEngineTest.java` | Mockito unit | 3 |
| `goal/GoalServiceTest.java` | Mockito unit | 4 |
| `grpc/FinanceGrpcServiceImplTest.java` | Mockito unit | 9 |

## bank-import-service/
Spring Boot `:8082`. Owns email scanning, PDF parsing, import orchestration.
- `build.gradle.kts` — depends on `:common`; adds `net.devh:grpc-client-spring-boot-starter`, `angus-mail`, `pdfbox`, spring-security
- `Dockerfile` — multi-stage; build context = project root; runs `./gradlew :bank-import-service:bootJar`
- `src/main/resources/application.yml` — port 8082, grpc.client.finance-service (plaintext), encryption.key
- `src/main/resources/db/migration/V1__bank_import_schema.sql` — `email_configs`, `statement_imports`, `import_failure_logs` (in `bank_import` schema)

### Java packages (`src/main/java/com/financeassistant/bankimport/`)
| Package | Contents |
|---|---|
| `.` | `BankImportApplication.java` (`@EnableScheduling`) |
| `config` | `SecurityConfig` — stateless, permits all (trusts gateway `X-User-Id` header) |
| `shared` | `AesEncryptionUtil` — AES-256-GCM encrypt/decrypt; random IV per encryption; key from `ENCRYPTION_KEY` env var |
| `emailconfig` | `EmailConfig.java` (entity), `EmailConfigRepository`, `EmailConfigService` (CRUD, encrypt-on-save), `EmailConfigController` (`/api/v1/email-configs`) |
| `emailconfig/dto` | `EmailConfigRequest` (validated), `EmailConfigResponse` (password excluded) |
| `imports` | `StatementImport.java` (entity), `ImportStatus.java` (PENDING/SUCCESS/FAILED/PARTIAL), `StatementImportRepository`, `StatementImportService` (orchestrates scan→parse→gRPC), `BankImportController` (`/api/v1/bank-imports`), `StatementImportJob` (`@Scheduled` 2am 1st of month) |
| `imports/dto` | `StatementImportResponse` |
| `parser` | `StatementParser` (interface: `parse(byte[])`, `bankName()`), `ParserRegistry` (case-insensitive map), `TpBankStatementParser` (PDFBox: column extraction, multi-line desc, VND dot/comma amounts), `RawStatementRow` (record) |
| `scanner` | `EmailScannerService` — IMAPS connect (Jakarta Mail), `SubjectTerm` search, PDF attachment extraction |

**gRPC client:** `@GrpcClient("finance-service")` injects `TransactionImportServiceBlockingStub` into `StatementImportService`. Calls `BatchImport` with `service_key` + `user_id` + rows.

### Tests (`src/test/java/com/financeassistant/bankimport/`)
| File | Type | Cases |
|---|---|---|
| `shared/AesEncryptionUtilTest.java` | Unit | 5 — round-trip, random IV, tamper, empty, Vietnamese unicode |
| `parser/TpBankStatementParserTest.java` | Unit | 9 — debit, credit, header skip, footer skip, multi-line, VND amounts, empty, 5-tx sample |
| `parser/ParserRegistryTest.java` | Unit | 4 — exact name, case-insensitive, unknown bank, multi-parser |
| `emailconfig/EmailConfigServiceTest.java` | Mockito unit | 8 — encrypt-on-create, defaults, re-encrypt, keep-old-pw, delete, not-found, list, decrypt |
| `imports/StatementImportServiceTest.java` | Mockito unit | 8 — enabled filter, config lookup, SUCCESS/PARTIAL/FAILED paths, no PDFs, listForUser |

## frontend/
Next.js 15 (App Router, `output: 'export'`) + TypeScript + Tailwind + Recharts.
- `next.config.ts` — static export, trailing slash, unoptimized images
- `Dockerfile` — multi-stage: `node:20-alpine` build → `nginx:alpine` serve `out/`
- `nginx.conf` — proxies `/api/` → `gateway:8080`; `proxy_buffering off` for SSE

### App routes (`src/app/`)
| Route | File | Description |
|---|---|---|
| `/` | `page.tsx` | Redirects to `/dashboard` or `/login` |
| `/login` | `(auth)/login/page.tsx` | Login form (RHF + Zod) |
| `/register` | `(auth)/register/page.tsx` | Register form |
| `/dashboard` | `(protected)/dashboard/page.tsx` | Summary + charts + budgets + goals + recs + ImportStatementCard |
| `/transactions` | `(protected)/transactions/page.tsx` | Paginated table + quick entry + CRUD |
| `/accounts` | `(protected)/accounts/page.tsx` | Account cards + CRUD |
| `/categories` | `(protected)/categories/page.tsx` | Income/Expense category lists + CRUD |
| `/budgets` | `(protected)/budgets/page.tsx` | Status bars + manage view + CRUD |
| `/goals` | `(protected)/goals/page.tsx` | Progress rings + contribute modal + CRUD |
| `/analytics` | `(protected)/analytics/page.tsx` | Trend line + pie chart + net worth area |
| `/recommendations` | `(protected)/recommendations/page.tsx` | Severity-sorted cards + dismiss |
| `/chat` | `(protected)/chat/page.tsx` | SSE streaming chat (native fetch) |
| `/statements` | `(protected)/statements/page.tsx` | Month picker, combined list, source badges (BANK/MANUAL/MERGED), coverage bar |
| `/settings/email-configs` | `(protected)/settings/email-configs/page.tsx` | Add/edit/delete email configs per bank |

### Key lib files (`src/lib/`)
| File | Description |
|---|---|
| `api/client.ts` | Axios instance + 401→refresh queue interceptor |
| `api/{resource}.ts` | Per-resource API functions (11 files) |
| `api/chat.ts` | SSE streaming via native `fetch` (bypass axios) |
| `auth/token-service.ts` | localStorage read/write + JWT decode + expiry check |
| `context/auth-context.tsx` | `AuthProvider` + `useAuth` hook (useReducer) |
| `types/` | All TypeScript interfaces for API responses (10 files) |
| `utils/currency.ts` | VND formatter + compact formatter |
| `utils/date.ts` | ISO date + Instant formatters |
| `utils/cn.ts` | `clsx` + `tailwind-merge` |

### Components (`src/components/`)
- `ui/` — Button, Card, Badge, Modal, Spinner, Input
- `layout/` — Sidebar (11-link nav with Statements + Settings, active state), TopBar
- `dashboard/` — SummaryCards, SpendingTrendChart, BudgetStatusList, RecentTransactions, GoalsSummary, RecommendationsBanner, ImportStatementCard (trigger button + last import status)
- `statements/` — MonthPicker, StatementTransactionList, SourceBadge, CoverageBar
- `transactions/` — TransactionForm (RHF), QuickEntryBar (debounced parse)

## Status
- Sprints 0–7 complete (monolith → microservices migration + bank import implemented)
- Frontend pages for `/statements` and `/settings/email-configs` scaffolded — components need implementation
- Next: frontend implementation for bank import UI (statements page, email config page, ImportStatementCard)
