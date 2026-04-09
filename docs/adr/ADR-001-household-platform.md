# ADR-001: Household Management Platform — Architecture

**Date:** 2026-03-22
**Status:** Accepted

---

## Context

The project expanded from a single-user personal finance assistant to a household management platform targeting married couples with 1–2 young children. This required decisions on service boundaries, multi-user data model, notification delivery, and child account management.

---

## Decision 1: Service Boundaries

**Chosen:** 6 backend services + frontend (Option B — domain-consolidated)

```
gateway              :8080
finance-service      :8081 / :9091 gRPC
bank-import-service  :8082
household-service    :8083
shopping-service     :8084
notification-service :8085
frontend             :3000
```

**Alternatives considered:**
- *Option A (9 services — one per domain):* Rejected. 9 services is operationally brutal for a solo dev. Notification fan-out from 4 sources to a 5th service multiplies inter-service calls without benefit at household scale.
- *Option C (modular monolith):* Rejected. Defeats the microservices learning objective and abandons the established gRPC/gateway pattern.

**Consequences:** household-service covers 3 subdomains (identity, chores, calendar) — enforces package-private boundaries at compile time to prevent monolith creep.

---

## Decision 2: Household-Scoped Data Model

**Chosen:** All entities carry `household_id`. Transactions additionally carry `user_id` as attribution ("who paid"), not access control.

**Finance data is fully shared:** any PARENT in the household sees all accounts, transactions, budgets, and goals. No private spending pockets.

**Data model:**
```sql
households (id UUID PK, name, invite_code VARCHAR(8) UNIQUE, created_at)

household_members (
  household_id UUID FK, user_id UUID FK,
  role ENUM(PARENT),
  display_name, avatar_url, joined_at
  PRIMARY KEY (household_id, user_id)
)

child_profiles (
  id UUID PK, household_id UUID FK,
  name, birth_date, avatar_url, points_balance INT DEFAULT 0
)
```

**Existing data migration:** V6 Flyway migration adds `household_id` FK to all finance-service entities. Repeatable migration `R__backfill_household_ids.sql` creates one household per existing user and sets them as PARENT.

**Alternatives considered:**
- *Per-entity visibility flags:* Rejected. Adds authz complexity without a stated need. Fully shared is simpler and matches the target use case.

---

## Decision 3: Multi-User JWT Model

**Chosen:** JWT embeds `householdId` and `role` alongside `sub: userId`. Gateway injects three downstream headers:
- `X-User-Id`
- `X-Household-Id`
- `X-User-Role`

Downstream services trust these headers without re-validating the JWT (gateway is the auth boundary).

**Onboarding state:** `householdId` is null in JWT when user has not yet created or joined a household. Services return 403 on null `householdId` for all household-scoped endpoints. Client must re-login after joining a household to get a refreshed token.

**Alternatives considered:**
- *Per-request membership lookup via RPC:* Rejected. Adds latency and a hard dependency on household-service for every request across all services. Token embedding is sufficient at household scale (2 members max).

---

## Decision 4: Children Are Parent-Managed Profiles

**Chosen:** Children are `child_profiles` rows — name, birth_date, avatar_url, points_balance. No login, no JWT. Parents act on behalf of children via `childProfileId` path or request params. Operations on child entities verify that the calling PARENT's `householdId` matches the child's `household_id`.

**Future upgrade path:** Add login account when child reaches appropriate age — `child_profiles.user_id` FK is nullable for this reason.

**Alternatives considered:**
- *Child login accounts:* Rejected. Age gates, parental controls, and restricted-scope JWTs add significant auth complexity for young children who won't self-manage the app.

---

## Decision 5: Notification Delivery — In-App SSE + Browser Push (VAPID)

**Chosen:** notification-service owns both channels:

1. **In-app inbox** — persisted `notifications` rows. SSE endpoint (`GET /api/v1/notifications/stream`) pushes new notifications to connected users in real-time.
2. **Browser push** — Web Push API via VAPID. Service worker in Next.js frontend receives push events when browser is not focused. Library: `nl.martijndwars:web-push`.

**Internal fan-out:** Other services call `POST /internal/notify` (authenticated by `X-Service-Key`) to create notifications. notification-service writes to DB, fires SSE, and sends Web Push asynchronously.

**Alternatives considered:**
- *Kafka/RabbitMQ event bus:* Rejected. Correct production pattern but 2-service-worth of operational overhead. HTTP fan-out is synchronous but household scale (2 adults) makes queuing unnecessary.
- *In-app only (no browser push):* Rejected per explicit user requirement.

---

## Decision 6: Shopping and Tasks as a Separate Service

**Chosen:** `shopping-service` (:8084) owns shopping lists + household tasks. Separate from household-service.

**Rationale:** Shopping lists and tasks are distinct from household identity/chores/calendar. Separate service keeps household-service under the 300-line-per-file guideline and maintains cleaner domain boundaries. Both are lightweight CRUDs that benefit from isolation.

**Alternatives considered:**
- *Merge into household-service:* Would push household-service to 5+ subdomains and ~10 entity types. Rejected to maintain package cohesion.

---

## Risk Register

| Risk | Score | Mitigation |
|---|---|---|
| JWT payload grows — stale `householdId` if user changes household | 4 | Re-login required after household join; 401 response clears client token |
| VAPID + Next.js static export — service worker registration complexity | 6 | Verify SW registration early in Phase 3; use `next-pwa` if manual SW proves brittle |
| household-service package creep across 3 subdomains | 4 | Enforce `package-private` visibility in Java; one package owns each DB table |
| V6 finance migration backfill fails for users with no household | 5 | Flyway repeatable migration wrapped in transaction; creates household atomically before FK update |
| iCal RRULE hand-rolled recurrence bugs | 5 | Use `ical4j` library — do not implement recurrence expansion manually |
| Notification SSE connection leak (emitter not cleaned up on disconnect) | 4 | Register `SseEmitter.onCompletion` / `onTimeout` callbacks to remove from emitter map |

---

## Non-Goals

- Mobile native app (web-first; responsive frontend)
- Bank sync via Plaid
- Multi-currency (VND hardcoded; `currency VARCHAR(3)` column reserved)
- Multi-household per user
- Social sharing or external visibility
- Service discovery (Eureka) or circuit breaker (Resilience4j)
- Child-facing UI (parents manage on their behalf)
