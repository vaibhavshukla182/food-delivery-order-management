# Food Delivery Order Management System

Spring Boot monolith for a food delivery order management system with cities, restaurants, menu management, customer ordering, delivery partner assignment, order lifecycle transitions, and ratings/reviews.

## Problem Summary

The system models a food delivery workflow at a practical backend level:

- Admins manage cities, restaurants, and delivery partner profiles.
- Restaurant owners manage their restaurant menu and move orders through fulfillment.
- Customers browse restaurants and menus, place orders, and review delivered orders.
- Delivery partners claim prepared orders and mark them delivered.

The main correctness requirements are preventing stock overselling during concurrent order placement, ensuring only one delivery partner can claim an order, and validating the order lifecycle.

## Assumptions

- The application is a single Spring Boot monolith.
- One user has exactly one role: `ADMIN`, `RESTAURANT_OWNER`, `CUSTOMER`, or `DELIVERY_PARTNER`.
- Each order belongs to one customer and one restaurant.
- Multi-restaurant carts are not supported.
- Payments are simulated with a mock card gateway.
- Menu stock is deducted when the customer places an order.
- Delivery assignment is offer-and-claim: eligible partners see open assignments and the first successful claim wins.
- Reviews are allowed only after delivery and only once per order.
- Authentication is HTTP Basic with in-memory users for this assignment version.

## Tech Stack

- **Java 21**: current LTS baseline configured in Maven.
- **Spring Boot 3.5**: web, validation, security, and application wiring.
- **Spring Data JPA / Hibernate**: ORM and repository abstraction.
- **H2**: in-memory database for local test execution.
- **PostgreSQL driver + Flyway dependencies**: intended runtime database and migration tooling.
- **Spring Security**: HTTP Basic authentication and role-based route protection.
- **JUnit 5, Mockito, Spring Security Test, MockMvc**: unit and integration testing.
- **Lombok**: reduces entity boilerplate.

## Architecture

The code is organized in a layered monolith:

- `controller`: REST endpoints and HTTP request/response handling.
- `dto`: request and response DTOs with Bean Validation annotations.
- `service`: transactional business logic and access checks.
- `repository`: Spring Data JPA repositories.
- `domain`: JPA entities and enums.
- `security`: HTTP Basic users and security filter chain.
- `event`: order placement/status events and async notification listener.
- `exception`: API exception types and global error handling.

Important services:

- `OrderPlacementService`: atomic customer order placement.
- `OrderLifecycleService`: allowed order status transitions.
- `DeliveryAssignmentService`: safe delivery partner claim and delivery completion.
- `ReviewService`: delivered-order review validation.

## Database Design Summary

Core entities:

- `User`
- `City`
- `Restaurant`
- `MenuItem`
- `Order`
- `OrderItem`
- `Payment`
- `DeliveryPartner`
- `DeliveryAssignment`
- `Review`

Key relationships:

- A city has many restaurants and delivery partners.
- A restaurant has one owner and many menu items/orders.
- An order has many order items, one payment, one optional delivery assignment, and one optional review.
- A delivery assignment has one order and, once claimed, one delivery partner.
- A review belongs to one delivered order, customer, and restaurant.

Important constraints in the entity model:

- `users.username` is unique.
- `restaurants.owner_user_id` is unique.
- `delivery_partners.user_id` is unique.
- `orders.idempotency_key` is unique when present.
- `order_items` are unique by `(order_id, menu_item_id)`.
- `payments.order_id`, `delivery_assignments.order_id`, and `reviews.order_id` are unique.

## API List

Base URL: `/api/v1`

Authentication: HTTP Basic.

Default users:

| Username | Password | Role |
|---|---|---|
| `admin` | `password` | `ADMIN` |
| `owner` | `password` | `RESTAURANT_OWNER` |
| `customer` | `password` | `CUSTOMER` |
| `partner` | `password` | `DELIVERY_PARTNER` |
| `partner2` | `password` | `DELIVERY_PARTNER` |

### Admin

- `GET /cities`
- `GET /cities/{id}`
- `POST /cities`
- `PUT /cities/{id}`
- `DELETE /cities/{id}`
- `GET /restaurants?cityId={cityId}`
- `GET /restaurants/{id}`
- `POST /restaurants`
- `PUT /restaurants/{id}`
- `DELETE /restaurants/{id}`
- `GET /delivery-partners`
- `GET /delivery-partners/{id}`
- `POST /delivery-partners`
- `PUT /delivery-partners/{id}`
- `DELETE /delivery-partners/{id}`

### Customer Browse and Orders

- `GET /cities`
- `GET /restaurants?cityId={cityId}`
- `GET /restaurants/{restaurantId}/menu`
- `POST /orders`
- `POST /orders/{orderId}/review`
- `GET /restaurants/{restaurantId}/reviews`

Example order request:

```json
{
  "restaurantId": 1,
  "items": [
    { "menuItemId": 10, "quantity": 2 }
  ],
  "payment": {
    "method": "MOCK_CARD",
    "mockCardNumber": "4111111111111111"
  },
  "deliveryAddress": "221B Baker Street"
}
```

Cards ending in `0000` simulate payment failure.

### Restaurant Owner

- `GET /restaurants/{restaurantId}/menu`
- `POST /restaurants/{restaurantId}/menu`
- `PUT /restaurants/{restaurantId}/menu/{menuItemId}`
- `DELETE /restaurants/{restaurantId}/menu/{menuItemId}`
- `GET /restaurants/{restaurantId}/orders?status={status}`
- `POST /orders/{orderId}/accept`
- `POST /orders/{orderId}/reject`
- `POST /orders/{orderId}/preparing`

### Delivery Partner

- `GET /delivery/available`
- `POST /delivery/assignments/{assignmentId}/claim`
- `POST /orders/{orderId}/delivered`

## Order Lifecycle

Validated transitions:

```text
PLACED -> ACCEPTED
ACCEPTED -> PREPARING
PREPARING -> OUT_FOR_DELIVERY
OUT_FOR_DELIVERY -> DELIVERED
```

Additional terminal paths are supported for restaurant/customer flows:

```text
PLACED -> REJECTED
PLACED -> CANCELLED
```

Invalid transitions return `409 INVALID_ORDER_STATE`.

## Concurrency Handling

### Stock Overselling Prevention

Order placement runs in one transaction:

1. Load customer and restaurant.
2. Aggregate requested item quantities.
3. Lock menu item rows using `PESSIMISTIC_WRITE`.
4. Validate all items belong to the same restaurant.
5. Validate item availability and stock.
6. Deduct stock.
7. Create order, order items, and payment.
8. Publish order placement event after successful persistence.

If stock is insufficient, the request returns `409 INSUFFICIENT_STOCK` and no order is created.

If mock payment fails, the transaction rolls back order creation and stock deduction.

### Delivery Assignment Contention

Delivery assignment claim uses a conditional update:

```text
UPDATE delivery_assignments
SET partner_id = ?, status = CLAIMED, claimed_at = ?
WHERE id = ? AND status = OPEN
```

Exactly one partner can claim an open assignment. Later attempts receive:

```json
{
  "code": "ASSIGNMENT_ALREADY_TAKEN",
  "message": "Delivery assignment ... has already been claimed"
}
```

## Async Notification Approach

The application publishes domain events for:

- order placement: `OrderPlacedEvent`
- order status changes: `OrderStatusChangedEvent`

`OrderNotificationListener` consumes these events with:

- `@TransactionalEventListener(phase = AFTER_COMMIT)`
- `@Async`

This means notification work is triggered only after the transaction commits and does not block the HTTP request flow. The current implementation logs notification fan-out; a future version can persist notification rows or integrate email/SMS/push providers.

## Testing Approach

The test suite includes both unit and H2-backed integration tests.

Unit tests cover:

- order placement business rules
- stock validation
- invalid lifecycle transitions
- delivery assignment already taken
- review validation

Integration tests cover:

- admin management APIs
- customer browse APIs
- restaurant menu and order APIs
- transactional order placement
- payment rollback
- concurrent stock locking
- delivery partner assignment contention
- RBAC/unauthorized role rejection
- ratings and reviews

Run all tests:

```bash
./mvnw test
```

Current suite: 53 tests.

## How To Run Locally

Prerequisites:

- Java 21+
- Maven wrapper from this repository

Run tests:

```bash
./mvnw test
```

Start the application:

```bash
./mvnw spring-boot:run
```

Example request:

```bash
curl -u admin:password http://localhost:8080/api/v1/cities
```

The app uses in-memory HTTP Basic users for authentication. Test/runtime data can be created through the admin APIs.

## Error Response Shape

Errors use a consistent response body:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Request validation failed",
  "details": {
    "rating": "must be less than or equal to 5"
  },
  "timestamp": "2026-06-16T12:00:00Z"
}
```

Common status codes:

- `400`: validation error
- `401`: unauthenticated
- `403`: authenticated but not allowed
- `404`: resource not found
- `409`: business conflict or invalid state
- `402`: mock payment failure

## AI Workflow Summary

AI assistance was used for:

- requirement analysis
- assumptions and design documentation
- API planning
- database schema planning
- code scaffolding
- test case generation
- refactoring suggestions

Human-owned decisions include:

- Spring Boot monolith architecture
- transaction boundaries
- pessimistic locking for menu stock
- conditional update for delivery assignment contention
- role-based access rules
- final review and validation

Supporting docs:

- `AGENTS.md`
- `SKILLS.md`
- `docs/requirements.md`
- `docs/assumptions.md`
- `docs/api-design.md`
- `docs/database-design.md`
- `docs/testing-strategy.md`
- `docs/ai-prompts.md`

## Future Improvements

- Replace in-memory users with database-backed authentication.
- Add JWT/session authentication if needed by clients.
- Add Flyway SQL migrations matching the JPA schema.
- Persist notification records and add retry handling.
- Add idempotency support for order placement retries.
- Add customer order history and cancellation APIs.
- Add stock restoration for rejected/cancelled orders.
- Add pagination and sorting to list endpoints.
- Add OpenAPI/Swagger documentation.
- Add Testcontainers PostgreSQL tests for dialect-faithful concurrency validation.
- Add Docker/CI/CD once deployment is in scope.
