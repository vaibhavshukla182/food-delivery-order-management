# Testing Strategy

Goal: prove core business guarantees — RBAC, atomic order placement, stock safety under concurrency, delivery claim contention, lifecycle correctness, async notification fan-out, and post-delivery reviews — with fast, reliable tests runnable via `./mvnw test`.

---

## Test Pyramid

| Layer | Scope | Tools | Count (target) |
|---|---|---|---|
| Unit | Pure business logic, state machine, mappers | JUnit 5, Mockito, AssertJ | ~25–35 |
| Integration | HTTP + DB + Security + Transactions | `@SpringBootTest`, `@AutoConfigureMockMvc`, Testcontainers or H2 | ~15–20 |
| (Optional) Concurrency | Multi-thread stock / claim scenarios | `@SpringBootTest`, `ExecutorService`, CountDownLatch | 2–4 |

No UI tests (out of scope). No external payment or notification providers to mock beyond in-process fakes.

---

## Test Infrastructure

### Profiles

- **`test`** — H2 in-memory, Flyway migrations, `@Async` enabled with sync executor option for deterministic notification tests.
- **`integration`** (optional) — PostgreSQL via Testcontainers for dialect-faithful locking tests.

### Shared fixtures

- `TestDataFactory` — builds users, restaurants, menu items with sensible defaults.
- `@WithMockUser` / custom `@WithUserDetails` for RBAC tests.
- `@Sql` or Flyway seed for baseline city/restaurant data where duplication would clutter tests.

### Dependencies already available

- `spring-boot-starter-test`
- `spring-security-test`
- H2 + Flyway

---

## Unit Tests

Unit tests isolate services with mocked repositories and collaborators. No Spring context unless testing configuration beans.

### 1. `OrderStateMachineTest`

Verify allowed and forbidden transitions:

| Test case | Expected |
|---|---|
| `PLACED → ACCEPTED` | allowed |
| `PLACED → DELIVERED` | rejected |
| `OUT_FOR_DELIVERY → DELIVERED` | allowed |
| `DELIVERED → PREPARING` | rejected |

### 2. `OrderServiceTest` (mocked dependencies)

| Test case | Assert |
|---|---|
| Happy-path placement | stock decremented, order `PLACED`, payment `CAPTURED` |
| Insufficient stock | `InsufficientStockException`, no `save(order)` |
| Payment failure | exception thrown, verify no order persisted (transaction rollback simulated via mock interaction order) |
| Idempotency replay | second call with same key returns existing order, repository save called once |
| Cancel while `PLACED` | stock restored, payment refunded |
| Cancel after `ACCEPTED` | `ConflictException` |

### 3. `MenuItemStockServiceTest`

| Test case | Assert |
|---|---|
| Decrement success | `stock_quantity` reduced |
| Decrement below zero | failure before update |

### 4. `DeliveryAssignmentServiceTest`

| Test case | Assert |
|---|---|
| Successful claim | assignment `CLAIMED`, order `OUT_FOR_DELIVERY` |
| Claim on non-OPEN assignment | `ConflictException` |
| Optimistic lock failure | `ConflictException` |

### 5. `ReviewServiceTest`

| Test case | Assert |
|---|---|
| Review on `DELIVERED` order | saved |
| Review on `PLACED` order | rejected |
| Non-owner customer | `ForbiddenException` |
| Update existing review | same `order_id`, updated rating |

### 6. `MockPaymentGatewayTest`

| Test case | Assert |
|---|---|
| Card not ending in `0000` | success |
| Card ending in `0000` | decline |

### 7. `NotificationEventListenerTest`

Use `@ExtendWith(MockitoExtension.class)`:

| Test case | Assert |
|---|---|
| Status change event | three `Notification` entities created (customer, owner, partner when assigned) |
| Missing partner on `ACCEPTED` | two notifications only |

### 8. DTO validation tests

`@ParameterizedTest` on request DTOs:

- empty items list → validation error
- quantity `0` or negative → validation error
- rating `6` → validation error

---

## Integration Tests

Integration tests boot the full application context (or web slice + JPA where appropriate) against H2 with Flyway.

### Security / RBAC

`@AutoConfigureMockMvc` + HTTP Basic or `@WithUserDetails`:

| Endpoint | Actor | Expected status |
|---|---|---|
| `POST /cities` | CUSTOMER | 403 |
| `POST /cities` | ADMIN | 201 |
| `POST /restaurants/{id}/menu` | other owner | 403 |
| `GET /orders/{id}` | unrelated customer | 403 |
| `POST /orders/{id}/accept` | CUSTOMER | 403 |

### Catalog flows

| Test | Assert |
|---|---|
| Admin creates city + restaurant | 201, persisted |
| Owner adds menu item | visible via `GET /menu` |
| Customer lists restaurants by city | filtered correctly |

### Atomic order placement

`OrderPlacementIntegrationTest`:

1. Seed restaurant with menu item `stock_quantity = 5`.
2. `POST /orders` with quantity 2.
3. Assert response `201`, order `PLACED`, payment `CAPTURED`.
4. Assert menu item stock now `3`.
5. Assert `order_items` and `payments` rows exist.

**Payment failure rollback:**

1. Use mock card ending `0000`.
2. Assert `402` (or `422` per final error mapping).
3. Assert stock unchanged, no order row.

### Stock overselling prevention (concurrency)

`ConcurrentOrderPlacementIntegrationTest`:

1. Menu item stock = 1.
2. Launch N=5 parallel `POST /orders` (different customers or same — stock is the constraint).
3. Use `CountDownLatch` to start threads simultaneously.
4. Assert exactly **1** success (`201`) and **4** failures (`409 INSUFFICIENT_STOCK`).
5. Assert final stock = 0.

Run against H2; optionally duplicate against Testcontainers PostgreSQL in a dedicated test class for submission confidence.

### Order lifecycle

`OrderLifecycleIntegrationTest` (single threaded, MockMvc chain):

```
CUSTOMER places order        → PLACED
OWNER accepts                → ACCEPTED
OWNER marks preparing        → PREPARING, assignment OPEN
PARTNER claims               → OUT_FOR_DELIVERY
PARTNER marks delivered      → DELIVERED
CUSTOMER submits review      → 201
```

Assert `order_status_history` row count matches transitions.

**Reject path:**

- Place → reject → stock restored, payment `REFUNDED`.

**Cancel path:**

- Place → cancel → stock restored.

### Delivery partner assignment contention

`DeliveryClaimConcurrencyIntegrationTest`:

1. Order in `PREPARING` with open assignment.
2. Two partners claim concurrently.
3. Assert exactly one `200`, one `409`.
4. Assert `delivery_assignments.partner_id` set once, order `OUT_FOR_DELIVERY`.

### Async notification fan-out

`NotificationIntegrationTest`:

**Option A (deterministic):** `@TestPropertySource` sets async executor to `SyncTaskExecutor` so listener runs inline — easier assertions.

**Option B (real async):** use `Awaitility.await().atMost(2, SECONDS).untilAsserted(…)` to poll `notifications` table.

Assertions after status change to `ACCEPTED`:

- Notification rows exist for customer and restaurant owner.
- HTTP response returned before notifications marked `SENT` (timing assertion optional).

After claim → delivered:

- Partner also receives notifications.

### Idempotency

Two identical `POST /orders` with same `Idempotency-Key`:

- Both return same `orderId`.
- Stock decremented only once.

Second request with same key but different body → `409 DUPLICATE_IDEMPOTENCY_KEY`.

### Validation and error handling

| Request | Expected |
|---|---|
| Missing `deliveryAddress` | 400 + validation details |
| Unknown `restaurantId` | 404 |
| Order from another restaurant's menu item | 422 |

---

## Test Data Management

| Approach | When |
|---|---|
| Flyway `V6__seed_demo_data.sql` | Manual exploration, demo video |
| `@BeforeEach` setup in integration tests | Isolated test state |
| `@Transactional` rollback on test class | Optional; avoids pollution but can mask transaction boundary bugs — prefer explicit cleanup or dedicated test DB for concurrency tests |

Concurrency tests must **not** use `@Transactional` on the test method (each thread needs its own transaction committed).

---

## Coverage Targets

| Area | Minimum integration coverage |
|---|---|
| RBAC on every controller group | at least one positive + one negative test |
| Order placement (success + payment fail) | yes |
| Concurrent stock | yes |
| Concurrent delivery claim | yes |
| Full lifecycle + review | yes |
| Async notifications | yes |
| Reject / cancel stock restore | yes |

JaCoCo is optional (not required by assignment); focus on behavior over line coverage.

---

## Running Tests

```bash
# All tests
./mvnw test

# Unit tests only
./mvnw test -Dtest="*Test"

# Integration tests only
./mvnw test -Dtest="*IntegrationTest"

# Single scenario
./mvnw test -Dtest=ConcurrentOrderPlacementIntegrationTest
```

---

## Implementation Order for Tests

Build tests alongside features (not after):

1. `OrderStateMachineTest` before lifecycle endpoints.
2. `OrderServiceTest` before `POST /orders`.
3. `OrderPlacementIntegrationTest` immediately after placement API.
4. `ConcurrentOrderPlacementIntegrationTest` before moving to delivery.
5. `DeliveryClaimConcurrencyIntegrationTest` after claim API.
6. `NotificationIntegrationTest` after `@Async` listener wired.
7. `ReviewServiceTest` + review integration test last.

This order catches regressions early and keeps `./mvnw test` green at every commit.

---

## What We Are Not Testing

- Performance / load testing
- Distributed transaction scenarios
- External notification delivery guarantees
- OAuth / token refresh flows
- Flyway migration rollback

These are explicitly out of scope per `docs/requirements.md`.
