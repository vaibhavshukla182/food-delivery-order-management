# API Design

Base URL: `/api/v1`

Authentication: HTTP Basic (`Authorization: Basic base64(username:password)`)

Content type: `application/json`

Error response shape:

```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Menu item 42 has insufficient stock",
  "details": { "menuItemId": 42, "requested": 3, "available": 1 },
  "timestamp": "2026-06-16T12:00:00Z"
}
```

---

## Role Permissions Summary

| Resource / Action | ADMIN | RESTAURANT_OWNER | CUSTOMER | DELIVERY_PARTNER |
|---|---|---|---|---|
| Manage cities | CRUD | — | — | — |
| Manage restaurants (any) | CRUD | — | read | read |
| Manage own restaurant / menu | — | CRUD | read | read |
| Browse catalog | read | read | read | read |
| Place / cancel own orders | — | — | create, cancel | — |
| Accept / reject restaurant orders | — | update | — | — |
| Advance kitchen / handoff status | — | update | — | — |
| View available delivery jobs | — | — | — | read |
| Claim delivery assignment | — | — | — | create |
| Update delivery status | — | — | — | update |
| Rate delivered orders | — | — | create | — |
| Manage delivery partners | CRUD | — | — | — |
| View notifications | own | own | own | own |

---

## Auth

### Register customer

`POST /auth/register`

Public. Creates a `CUSTOMER` account.

**Request**

```json
{
  "username": "alice",
  "password": "secret123",
  "displayName": "Alice"
}
```

**Response** `201 Created`

---

## Admin — Cities

### List cities

`GET /cities`

Roles: all authenticated users.

### Create city

`POST /cities`

Role: `ADMIN`

```json
{ "name": "Bengaluru", "state": "Karnataka", "country": "IN" }
```

### Get / update / delete city

`GET /cities/{cityId}`  
`PUT /cities/{cityId}`  
`DELETE /cities/{cityId}`

Role: `ADMIN` (mutations), all authenticated (read).

---

## Admin — Restaurants and Partners

### Create restaurant

`POST /restaurants`

Role: `ADMIN`

```json
{
  "cityId": 1,
  "name": "Spice Route",
  "ownerUserId": 5,
  "address": "MG Road"
}
```

### List restaurants

`GET /restaurants?cityId={cityId}`

All authenticated users. Filter by city optional.

### Create delivery partner profile

`POST /delivery-partners`

Role: `ADMIN`

```json
{
  "userId": 9,
  "cityId": 1,
  "vehicleType": "BIKE"
}
```

---

## Restaurant Owner — Menu

### List menu items

`GET /restaurants/{restaurantId}/menu`

All authenticated users.

### Create menu item

`POST /restaurants/{restaurantId}/menu`

Role: `RESTAURANT_OWNER` (own restaurant only)

```json
{
  "name": "Masala Dosa",
  "description": "Crispy rice crepe",
  "price": 120.00,
  "stockQuantity": 50,
  "available": true
}
```

### Update / delete menu item

`PUT /restaurants/{restaurantId}/menu/{menuItemId}`  
`DELETE /restaurants/{restaurantId}/menu/{menuItemId}`

Role: `RESTAURANT_OWNER` (own restaurant only).

Stock may be updated here; concurrent orders still protected at placement time via row lock.

---

## Customer — Orders

### Place order (atomic stock + payment)

`POST /orders`

Role: `CUSTOMER`

Headers:

- `Idempotency-Key: <uuid>` (optional but recommended)

**Request**

```json
{
  "restaurantId": 1,
  "items": [
    { "menuItemId": 10, "quantity": 2 },
    { "menuItemId": 11, "quantity": 1 }
  ],
  "payment": {
    "method": "MOCK_CARD",
    "mockCardNumber": "4111111111111111"
  },
  "deliveryAddress": "221B Baker Street, Bengaluru"
}
```

**Behavior (single transaction)**

1. Validate restaurant open and items belong to restaurant.
2. Lock menu item rows (`FOR UPDATE`).
3. Verify stock and availability.
4. Decrement stock.
5. Create `orders` row in `PLACED` status.
6. Create `order_items` rows.
7. Create `payments` row; run mock payment (`mockCardNumber` ending in `0000` simulates failure).
8. Commit or rollback entirely.

**Response** `201 Created`

```json
{
  "id": 100,
  "status": "PLACED",
  "restaurantId": 1,
  "totalAmount": 360.00,
  "paymentStatus": "CAPTURED",
  "items": [ ... ]
}
```

**Errors**

- `409 INSUFFICIENT_STOCK` — concurrent oversell prevented
- `402 PAYMENT_FAILED` — mock gateway declined; no order persisted
- `409 DUPLICATE_IDEMPOTENCY_KEY` — same key, different payload

### Get order

`GET /orders/{orderId}`

Role: customer (own order), restaurant owner (own restaurant), delivery partner (assigned), admin.

### List my orders

`GET /orders/me`

Role: `CUSTOMER`

### Cancel order

`POST /orders/{orderId}/cancel`

Role: `CUSTOMER` (own order, only while `PLACED`)

Restores stock inside the same transaction.

---

## Restaurant Owner — Order Fulfillment

### List incoming orders

`GET /restaurants/{restaurantId}/orders?status=PLACED`

Role: `RESTAURANT_OWNER` (own restaurant)

### Accept order

`POST /orders/{orderId}/accept`

Role: `RESTAURANT_OWNER`

Transition: `PLACED` → `ACCEPTED`

Publishes async notification fan-out.

### Reject order

`POST /orders/{orderId}/reject`

Role: `RESTAURANT_OWNER`

Transition: `PLACED` → `REJECTED`

Restores stock. Triggers refund on mock payment record.

### Mark preparing

`POST /orders/{orderId}/preparing`

Role: `RESTAURANT_OWNER`

Transition: `ACCEPTED` → `PREPARING`

When status becomes `PREPARING`, a `delivery_assignments` row is created in `OPEN` state so partners can claim it.

---

## Delivery Partner — Assignment Contention

### List available assignments

`GET /delivery/available?cityId={cityId}`

Role: `DELIVERY_PARTNER`

Returns orders in `PREPARING` with an `OPEN` assignment in the partner's city.

### Claim assignment (first wins)

`POST /delivery/assignments/{assignmentId}/claim`

Role: `DELIVERY_PARTNER`

**Behavior**

- Optimistic lock on `delivery_assignments.version`.
- If still `OPEN`, set `partner_id`, status `CLAIMED`, order status → `OUT_FOR_DELIVERY`.
- Concurrent claims: first commit succeeds; others receive `409 ASSIGNMENT_ALREADY_CLAIMED`.

**Response** `200 OK`

### Update delivery progress

`POST /orders/{orderId}/delivered`

Role: `DELIVERY_PARTNER` (assigned partner only)

Transition: `OUT_FOR_DELIVERY` → `DELIVERED`

---

## Customer — Ratings and Reviews

### Submit or update review

`POST /orders/{orderId}/review`

Role: `CUSTOMER` (own delivered order)

```json
{
  "rating": 5,
  "comment": "Fast delivery, food was hot."
}
```

Rules:

- Order must be `DELIVERED`.
- One review per order; repeat POST updates existing review.

**Response** `201 Created` or `200 OK`

### Get restaurant reviews

`GET /restaurants/{restaurantId}/reviews`

Public to authenticated users.

---

## Notifications

### List my notifications

`GET /notifications/me`

Role: any authenticated user

Returns async fan-out records generated from order status changes.

---

## Order Lifecycle

```mermaid
stateDiagram-v2
    [*] --> PLACED: customer places order
    PLACED --> ACCEPTED: restaurant accepts
    PLACED --> REJECTED: restaurant rejects
    PLACED --> CANCELLED: customer cancels
    ACCEPTED --> PREPARING: restaurant starts prep
    PREPARING --> OUT_FOR_DELIVERY: partner claims assignment
    OUT_FOR_DELIVERY --> DELIVERED: partner confirms delivery
    REJECTED --> [*]
    CANCELLED --> [*]
    DELIVERED --> [*]
```

| From | To | Actor | Side effects |
|---|---|---|---|
| — | `PLACED` | Customer | Stock decremented, payment captured |
| `PLACED` | `ACCEPTED` | Restaurant owner | Notify customer + partners |
| `PLACED` | `REJECTED` | Restaurant owner | Stock restored, payment refunded |
| `PLACED` | `CANCELLED` | Customer | Stock restored, payment refunded |
| `ACCEPTED` | `PREPARING` | Restaurant owner | Create open delivery assignment |
| `PREPARING` | `OUT_FOR_DELIVERY` | Delivery partner (claim) | Assignment claimed, notify all parties |
| `OUT_FOR_DELIVERY` | `DELIVERED` | Delivery partner | Enable review, notify all parties |

Every transition publishes `OrderStatusChangedEvent` → async notification fan-out to customer, restaurant owner, and assigned partner (when applicable).

---

## Stock Overselling Prevention

Handled entirely in `OrderService.placeOrder()`:

1. Sort menu item IDs to avoid deadlock when locking multiple rows.
2. `SELECT * FROM menu_items WHERE id IN (…) FOR UPDATE`.
3. Validate `stock_quantity >= requested` for each line.
4. Decrement stock before inserting order rows.
5. Roll back all changes if payment fails.

Concurrent requests for the last unit: one succeeds (`201`), others fail with `409 INSUFFICIENT_STOCK`.

---

## Atomic Order Placement with Payment

All steps run in one `@Transactional` boundary:

```
BEGIN
  lock menu items
  validate + decrement stock
  insert order (PLACED)
  insert order_items
  insert payment (PENDING)
  call MockPaymentGateway.charge()
  update payment (CAPTURED | FAILED)
  if FAILED → throw → ROLLBACK
COMMIT
```

Idempotency: if `Idempotency-Key` already exists, return the previously created order response without re-running side effects.

---

## Async Notification Fan-out

On successful status transition:

1. `OrderService` commits transaction.
2. Publishes `OrderStatusChangedEvent` (order id, old status, new status, actor).
3. `NotificationEventListener` (`@Async`) creates three `notifications` rows:
   - customer user id
   - restaurant owner user id
   - delivery partner user id (if assigned)
4. HTTP response returns immediately; listener runs on a task executor thread.

This satisfies "without blocking the calling flow" while remaining testable via `notifications` table assertions and `@Async` test configuration.

---

## API Implementation Notes

- DTOs separate from JPA entities; MapStruct or manual mappers.
- Pagination on list endpoints: `?page=0&size=20`.
- OpenAPI spec generated via `springdoc-openapi` (optional stretch).
- All mutating endpoints return the updated resource or `204` where appropriate.
