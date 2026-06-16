# Assumptions

This document captures scoping decisions for the food delivery order management monolith. Every assumption below is intentional and will be reflected in the API, schema, and tests.

## Architecture

| Assumption | Rationale |
|---|---|
| Single Spring Boot monolith | Required by assignment; keeps transactions and RBAC simple. |
| PostgreSQL for runtime, H2 for tests | Already configured in `pom.xml` with Flyway; PostgreSQL supports row-level locking needed for stock and assignment contention. |
| Flyway for schema versioning | Migrations are reproducible and reviewable; aligns with existing project setup. |
| Layered packages: `controller`, `service`, `repository`, `domain`, `dto`, `security`, `event`, `exception` | Standard Spring structure; keeps business rules testable without HTTP. |

## Authentication and Authorization

| Assumption | Rationale |
|---|---|
| HTTP Basic authentication with BCrypt-hashed passwords | Meets "basic RBAC" without OAuth/SSO/MFA (explicitly out of scope). |
| One `User` account maps to exactly one role | Simplifies `@PreAuthorize` rules; a person cannot be both customer and delivery partner in v1. |
| Role stored as enum: `ADMIN`, `RESTAURANT_OWNER`, `CUSTOMER`, `DELIVERY_PARTNER` | Matches the four roles in the requirement. |
| Users are bootstrapped via Flyway seed data and an admin registration endpoint is not exposed publicly | Avoids open admin creation; admin account created at startup for demos and tests. |
| Restaurant owners and delivery partners are linked to their operational entities via foreign keys | Owner can only manage their restaurant; partner can only act on assigned orders. |

## Domain Scope

| Assumption | Rationale |
|---|---|
| A **city** groups restaurants; customers browse restaurants within a city | Supports "multiple restaurants across cities" without building geo-spatial search. |
| An **order** belongs to one restaurant and one customer | Standard food-delivery constraint; mixed-restaurant carts are out of scope. |
| **Menu items** have price, availability flag, and integer `stock_quantity` | Stock overselling prevention requires a concrete inventory model. |
| **Payments** are simulated synchronously inside the placement transaction | Real payment gateways are out of scope; we model payment state atomically with the order. |
| Payment methods: `MOCK_CARD` only in v1 | Enough to demonstrate atomic order + payment without PCI scope. |
| **Delivery assignment** is offer-and-claim: eligible partners see available orders and claim one | Models "multiple partners contending for the same order" cleanly. |
| One active delivery partner per order | First successful claim wins; no multi-partner split deliveries. |
| **Ratings** are allowed only after order reaches `DELIVERED` | Matches post-delivery review requirement. |
| One rating per order per customer | Prevents review spam; idempotent re-submit updates existing review. |
| **Notifications** are persisted and dispatched asynchronously; no external SMS/email/push providers | Fan-out behavior is demonstrated in-process without third-party integrations. |

## Order Lifecycle

| Assumption | Rationale |
|---|---|
| States: `PLACED`, `ACCEPTED`, `REJECTED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED` | Covers required lifecycle plus reject/cancel edge cases. |
| Only restaurant owner may accept or reject a `PLACED` order | Matches role definition. |
| Status transitions are validated in a dedicated state machine service | Prevents illegal jumps (e.g. `PLACED` → `DELIVERED`). |
| Customer may cancel only while order is `PLACED` and not yet accepted | Balances customer control with restaurant workflow. |
| Stock is decremented at placement, not at acceptance | Prevents overselling while orders await restaurant action; restored on reject/cancel. |

## Concurrency

| Assumption | Rationale |
|---|---|
| Stock updates use **pessimistic write lock** (`SELECT … FOR UPDATE`) on `menu_items` rows inside the placement transaction | Prevents overselling under concurrent orders for the same item. |
| Delivery partner claim uses **optimistic locking** (`@Version` on `delivery_assignments`) | First commit wins; concurrent claims on the same order return `409 Conflict`. |
| Idempotency key supported on order placement (`Idempotency-Key` header) | Safe retries without duplicate orders/payments under network failures. |

## Async Notifications

| Assumption | Rationale |
|---|---|
| Order status changes publish an `OrderStatusChangedEvent` | Decouples HTTP handlers from notification delivery. |
| `@Async` listener fans out to customer, restaurant owner, and assigned delivery partner | Satisfies async fan-out without blocking the caller. |
| Notifications stored in `notifications` table with `PENDING` → `SENT` / `FAILED` | Auditable, testable, and survives process restarts in dev. |
| Failures in notification delivery do **not** roll back the order status change | Status update is source of truth; notifications are best-effort side effects. |

## Validation and Errors

| Assumption | Rationale |
|---|---|
| Bean Validation (`@Valid`, `@NotNull`, etc.) on request DTOs | Required by assignment. |
| Global `@RestControllerAdvice` maps domain exceptions to consistent JSON error responses | `{ "code", "message", "details", "timestamp" }` shape across APIs. |
| HTTP status conventions: `400` validation, `401` unauthenticated, `403` forbidden, `404` not found, `409` conflict (stock, assignment, state), `422` business rule violation | Predictable client behavior. |

## Out of Scope (Confirmed)

- UI / frontend
- Deployment, Docker, CI/CD
- Microservices, message brokers (Kafka/RabbitMQ)
- OAuth, SSO, MFA
- Production observability (metrics, tracing, alerting)
- Real payment gateway integration
- Route optimization, live GPS tracking, surge pricing
- Multi-restaurant cart checkout

## Implementation Phases

1. **Foundation** — Flyway schema, entities, security, error handling, seed data.
2. **Catalog** — Cities, restaurants, menu CRUD with RBAC.
3. **Ordering** — Atomic placement with stock lock, mock payment, idempotency.
4. **Fulfillment** — Order lifecycle, delivery partner claim contention, async notifications.
5. **Reviews** — Post-delivery ratings.
6. **Tests** — Unit tests for services/state machine; integration tests for concurrent flows.
