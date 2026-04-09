# Household Finance Assistant

A household management platform for couples with young children. Covers shared finances, chores, family calendar, shopping lists, and household tasks — built as a microservices learning project.

## Features

- **Finance** — accounts, transactions (manual + bank import), budgets, goals, analytics, AI chat
- **Bank Import** — scans Gmail for bank statements, parses PDFs, imports via gRPC
- **Household** — member management, child profiles (parent-managed), invite flow
- **Chores** — chore library, assignments, completion tracking, points for kids
- **Calendar** — family events with recurrence (iCal RRULE), reminders
- **Shopping** — multi-list checklist, one-off household tasks
- **Notifications** — in-app inbox (SSE) + browser push (VAPID Web Push)

## Architecture

```
gateway              :8080   Spring Cloud Gateway — JWT auth, routing
finance-service      :8081   Accounts, transactions, budgets, goals, AI chat
                     :9091   gRPC — bank import ingestion
bank-import-service  :8082   Email scan, PDF parse, import orchestration
household-service    :8083   Household identity, chores, calendar
shopping-service     :8084   Shopping lists, household tasks
notification-service :8085   SSE inbox, VAPID Web Push
frontend             :3000   Next.js 15 static export
```

All services share a single PostgreSQL instance but own distinct schemas. Cross-schema queries are not allowed — services communicate via HTTP or gRPC only.

See [`docs/adr/ADR-001-household-platform.md`](docs/adr/ADR-001-household-platform.md) for architecture decisions.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3, Spring Cloud Gateway |
| Service comm | gRPC (protobuf), REST |
| Database | PostgreSQL 16, Flyway, Spring Data JPA |
| Frontend | Next.js 15 (App Router, static export), TanStack Query v5 |
| Notifications | Server-Sent Events, Web Push (VAPID) |
| Build | Gradle multi-module |
| Infra | Docker Compose |

## Getting Started

### Prerequisites

- Java 21
- Docker + Docker Compose
- Node.js 20+

### Environment

Copy and fill in the required secrets:

```bash
cp .env.example .env
```

Required variables:

```
JWT_SECRET=          # base64, min 32 chars — openssl rand -base64 64
ANTHROPIC_API_KEY=   # sk-ant-... (required for AI chat)
SERVICE_KEY=         # random string, min 32 chars
ENCRYPTION_KEY=      # base64 32 bytes — openssl rand -base64 32
VAPID_PUBLIC_KEY=    # generate with web-push CLI
VAPID_PRIVATE_KEY=
VAPID_SUBJECT=       # mailto:you@example.com
```

> Dev Compose has hardcoded values for all secrets except `ANTHROPIC_API_KEY` and VAPID keys.

### Run with Docker

```bash
# All services (production mode)
docker compose up --build

# Development (hot-reload)
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

### Run locally

```bash
# Backend (requires Postgres on :5432)
./gradlew :finance-service:bootRun
./gradlew :household-service:bootRun
# ... etc

# Frontend
cd frontend && npm install && npm run dev
```

## Build & Test

```bash
# Build all modules
./gradlew build

# Run tests (unit tests run instantly; integration tests require Docker)
./gradlew :finance-service:test
./gradlew :household-service:test
./gradlew :shopping-service:test
./gradlew :notification-service:test

# Frontend typecheck
cd frontend && npx tsc --noEmit
```

## Project Structure

```
common/               ApiResponse<T>, gRPC proto stubs (no Spring)
gateway/              JWT validation, route forwarding
finance-service/      Accounts, transactions, budgets, goals, AI, bank import ingestion
bank-import-service/  Email scan, PDF parsing, gRPC client
household-service/    identity/, chore/, schedule/ subdomains
shopping-service/     list/, task/ subdomains
notification-service/ inbox/, push/, internal/ subdomains
frontend/             Next.js app — auth, finance, household, shopping, notifications
docs/adr/             Architecture decision records
```

## Auth Model

JWT claims: `{ sub: userId, householdId, role: "PARENT" }`

The gateway validates the JWT and injects `X-User-Id`, `X-Household-Id`, and `X-User-Role` headers into every downstream request. Downstream services trust these headers without re-validating the token.

All finance data is household-scoped — any PARENT sees all accounts, transactions, budgets, and goals. Children are parent-managed profiles with no login.
