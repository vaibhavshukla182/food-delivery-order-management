# Database Design

Database: **PostgreSQL** (runtime), **H2** (tests)

Schema management: **Flyway** migrations under `src/main/resources/db/migration/`

Naming: snake_case tables and columns; surrogate `BIGINT` primary keys; `created_at` / `updated_at` on all mutable tables.

---

## Entity Relationship Overview

```mermaid
erDiagram
    users ||--o| restaurants : owns
    users ||--o| delivery_partners : is
    users ||--o{ orders : places
    users ||--o{ reviews : writes
    users ||--o{ notifications : receives

    cities ||--o{ restaurants : contains
    cities ||--o{ delivery_partners : serves

    restaurants ||--o{ menu_items : has
    restaurants ||--o{ orders : receives

    orders ||--|{ order_items : contains
    orders ||--|| payments : has
    orders ||--o| delivery_assignments : has
    orders ||--o| reviews : has

    menu_items ||--o{ order_items : referenced_by
    delivery_partners ||--o{ delivery_assignments : claims
```

---

## Core Entities

### `users`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| username | VARCHAR(100) UNIQUE NOT NULL | Login identifier |
| password_hash | VARCHAR(255) NOT NULL | BCrypt |
| display_name | VARCHAR(150) | |
| role | VARCHAR(30) NOT NULL | `ADMIN`, `RESTAURANT_OWNER`, `CUSTOMER`, `DELIVERY_PARTNER` |
| active | BOOLEAN DEFAULT TRUE | |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

### `cities`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| name | VARCHAR(100) NOT NULL | |
| state | VARCHAR(100) | |
| country | VARCHAR(2) DEFAULT 'IN' | |
| created_at | TIMESTAMPTZ | |

Unique: `(name, state, country)`

### `restaurants`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| city_id | BIGINT FK → cities | |
| owner_user_id | BIGINT FK → users UNIQUE | One owner per restaurant in v1 |
| name | VARCHAR(150) NOT NULL | |
| address | VARCHAR(255) | |
| active | BOOLEAN DEFAULT TRUE | |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Index: `city_id`

### `menu_items`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| restaurant_id | BIGINT FK → restaurants | |
| name | VARCHAR(150) NOT NULL | |
| description | TEXT | |
| price | NUMERIC(10,2) NOT NULL | CHECK price >= 0 |
| stock_quantity | INT NOT NULL DEFAULT 0 | CHECK stock_quantity >= 0 |
| available | BOOLEAN DEFAULT TRUE | Soft disable without delete |
| version | BIGINT DEFAULT 0 | Optimistic lock for admin stock edits (optional) |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Index: `restaurant_id`

**Stock locking:** placement transaction uses `SELECT … FOR UPDATE` on these rows (pessimistic), not the JPA `@Version` field, to guarantee no oversell.

### `orders`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| customer_user_id | BIGINT FK → users | |
| restaurant_id | BIGINT FK → restaurants | |
| status | VARCHAR(30) NOT NULL | See lifecycle enum |
| total_amount | NUMERIC(10,2) NOT NULL | Snapshot at placement |
| delivery_address | VARCHAR(255) NOT NULL | |
| idempotency_key | VARCHAR(64) UNIQUE | Nullable; dedupe retries |
| version | BIGINT DEFAULT 0 | Optimistic lock on status updates |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Indexes: `(restaurant_id, status)`, `(customer_user_id)`, `(idempotency_key)`

### `order_items`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| order_id | BIGINT FK → orders | |
| menu_item_id | BIGINT FK → menu_items | |
| menu_item_name | VARCHAR(150) | Snapshot |
| unit_price | NUMERIC(10,2) | Snapshot |
| quantity | INT NOT NULL | CHECK quantity > 0 |
| line_total | NUMERIC(10,2) NOT NULL | |

Unique: `(order_id, menu_item_id)`

### `payments`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| order_id | BIGINT FK → orders UNIQUE | One payment per order |
| amount | NUMERIC(10,2) NOT NULL | |
| method | VARCHAR(30) NOT NULL | `MOCK_CARD` |
| status | VARCHAR(30) NOT NULL | `PENDING`, `CAPTURED`, `FAILED`, `REFUNDED` |
| gateway_reference | VARCHAR(100) | Mock transaction id |
| failure_reason | VARCHAR(255) | |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Payment row is created in the same transaction as the order; status must be `CAPTURED` before commit.

### `delivery_partners`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| user_id | BIGINT FK → users UNIQUE | |
| city_id | BIGINT FK → cities | Partners operate in one city |
| vehicle_type | VARCHAR(30) | `BIKE`, `CAR`, etc. |
| active | BOOLEAN DEFAULT TRUE | |
| created_at | TIMESTAMPTZ | |

### `delivery_assignments`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| order_id | BIGINT FK → orders UNIQUE | One assignment slot per order |
| partner_id | BIGINT FK → delivery_partners NULL | Set on claim |
| status | VARCHAR(30) NOT NULL | `OPEN`, `CLAIMED`, `CANCELLED` |
| version | BIGINT DEFAULT 0 | **Optimistic lock for claim contention** |
| claimed_at | TIMESTAMPTZ | |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Index: `(status)` where status = `OPEN` (partial index on PostgreSQL; plain index on H2)

**Claim contention:** `UPDATE delivery_assignments SET partner_id = ?, status = 'CLAIMED', version = version + 1 WHERE id = ? AND status = 'OPEN' AND version = ?`. Zero rows updated → conflict.

### `reviews`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| order_id | BIGINT FK → orders UNIQUE | One review per order |
| customer_user_id | BIGINT FK → users | |
| restaurant_id | BIGINT FK → restaurants | Denormalized for queries |
| rating | SMALLINT NOT NULL | CHECK rating BETWEEN 1 AND 5 |
| comment | TEXT | |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Index: `restaurant_id`

### `notifications`

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| recipient_user_id | BIGINT FK → users | |
| order_id | BIGINT FK → orders | |
| event_type | VARCHAR(50) NOT NULL | e.g. `ORDER_STATUS_CHANGED` |
| channel | VARCHAR(30) DEFAULT 'IN_APP' | |
| payload | JSONB (PG) / CLOB (H2) | `{ "oldStatus", "newStatus", "orderId" }` |
| status | VARCHAR(20) NOT NULL | `PENDING`, `SENT`, `FAILED` |
| created_at | TIMESTAMPTZ | |
| sent_at | TIMESTAMPTZ | |

Index: `(recipient_user_id, created_at DESC)`

### `order_status_history` (audit)

| Column | Type | Notes |
|---|---|---|
| id | BIGSERIAL PK | |
| order_id | BIGINT FK → orders | |
| from_status | VARCHAR(30) | |
| to_status | VARCHAR(30) NOT NULL | |
| changed_by_user_id | BIGINT FK → users | |
| changed_at | TIMESTAMPTZ DEFAULT NOW() | |

Supports debugging lifecycle transitions and integration test assertions.

---

## Enumerations

### Order status

`PLACED`, `ACCEPTED`, `REJECTED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`

### Payment status

`PENDING`, `CAPTURED`, `FAILED`, `REFUNDED`

### Delivery assignment status

`OPEN`, `CLAIMED`, `CANCELLED`

---

## Concurrency Strategies

### 1. Stock overselling prevention

**Problem:** Two customers order the last unit of a menu item simultaneously.

**Solution:** Pessimistic write lock inside placement transaction.

```sql
-- executed in OrderRepository.lockMenuItemsForUpdate(ids)
SELECT id, stock_quantity, available
FROM menu_items
WHERE id IN (:ids)
ORDER BY id
FOR UPDATE;
```

Then conditional decrement:

```sql
UPDATE menu_items
SET stock_quantity = stock_quantity - :qty, updated_at = NOW()
WHERE id = :id AND stock_quantity >= :qty;
```

If `updatedRows == 0`, throw `InsufficientStockException`.

All of this occurs before `orders` / `payments` inserts so failed stock checks never leave orphan payment attempts.

### 2. Delivery partner assignment contention

**Problem:** Multiple partners tap "claim" on the same order at the same time.

**Solution:** Optimistic locking on `delivery_assignments.version` via JPA `@Version`.

Only one transaction succeeds; others get `OptimisticLockException` → mapped to `409 ASSIGNMENT_ALREADY_CLAIMED`.

Alternative considered: `UPDATE … WHERE status = 'OPEN'` with row count check — equivalent semantics; JPA `@Version` is chosen for clarity in the monolith.

### 3. Order status transitions

**Problem:** Double accept or stale status update.

**Solution:** `orders.version` + state machine validation. Illegal transitions rejected before flush.

---

## Atomic Order Placement Transaction

Single database transaction boundary:

| Step | Table | Operation |
|---|---|---|
| 1 | `menu_items` | `FOR UPDATE` + decrement stock |
| 2 | `orders` | INSERT `PLACED` |
| 3 | `order_items` | INSERT lines |
| 4 | `payments` | INSERT `PENDING` |
| 5 | mock gateway | in-memory call |
| 6 | `payments` | UPDATE `CAPTURED` or throw |
| 7 | `order_status_history` | INSERT initial row |

On `REJECTED` / `CANCELLED`:

| Step | Table | Operation |
|---|---|---|
| 1 | `orders` | status update |
| 2 | `order_items` | read quantities |
| 3 | `menu_items` | increment stock |
| 4 | `payments` | UPDATE `REFUNDED` |

---

## Async Notification Fan-out (Persistence)

Notifications are **written asynchronously** after commit, not inside the order transaction:

1. Main thread commits order status change.
2. Spring publishes application event post-commit (`@TransactionalEventListener(phase = AFTER_COMMIT)`).
3. Async listener inserts 1–3 rows into `notifications` with `PENDING`.
4. Simulated sender marks them `SENT`.

This keeps the HTTP thread unblocked while still providing durable evidence of fan-out for tests and debugging.

---

## Flyway Migration Plan

| Migration | Purpose |
|---|---|
| `V1__create_users_and_cities.sql` | Core identity + geography |
| `V2__create_restaurants_and_menu.sql` | Catalog |
| `V3__create_orders_and_payments.sql` | Ordering + payment |
| `V4__create_delivery_and_reviews.sql` | Fulfillment + ratings |
| `V5__create_notifications_and_history.sql` | Async fan-out + audit |
| `V6__seed_demo_data.sql` | Admin, sample city, restaurant, users, menu |

---

## Indexing and Query Patterns

| Query | Index |
|---|---|
| Restaurants by city | `restaurants(city_id)` |
| Menu by restaurant | `menu_items(restaurant_id)` |
| Incoming orders for restaurant | `orders(restaurant_id, status)` |
| Customer order history | `orders(customer_user_id, created_at DESC)` |
| Open delivery jobs | `delivery_assignments(status)` |
| Partner lookup | `delivery_partners(user_id)` UNIQUE |
| Idempotent replay | `orders(idempotency_key)` UNIQUE |

---

## H2 Test Considerations

- Use `MODE=PostgreSQL` in test `application.properties` for compatibility with `JSONB` (mapped to VARCHAR in H2 if needed).
- `FOR UPDATE` is supported in H2 2.x for integration tests of stock locking.
- Flyway runs the same migrations in test profile against in-memory H2.

---

## Ratings and Reviews Rules (DB + Service)

- Unique constraint on `reviews(order_id)` enforces one review per order.
- Application validates order status = `DELIVERED` and `customer_user_id` matches authenticated user before insert/update.
- `restaurant_id` denormalized on insert from `orders.restaurant_id` for efficient `GET /restaurants/{id}/reviews` without extra joins.
