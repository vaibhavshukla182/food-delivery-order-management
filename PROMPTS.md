# PROMPTS.md

This file records the meaningful AI prompts used during development of the Food Delivery Order Management System.

## Global Cursor Instruction

Use a real persistence layer with Spring Data JPA repositories and relational database entities.

Do not use HashMap, in-memory maps, or in-memory collections as the source of truth for business data.

The application must be a Spring Boot monolith using a relational database.

All core application state must be persisted using JPA repositories.

Prioritize maintainability, readability, and testability.

Generate production-quality code with validation, error handling, and tests.

---

## Prompt 1: Requirement Analysis and Planning

### Tool

Cursor Chat

### Prompt

Read `docs/requirements.md`.

Do not generate code yet.

Create a detailed implementation plan for a Spring Boot monolith food delivery order management system.

Generate content for:

* `docs/assumptions.md`
* `docs/api-design.md`
* `docs/database-design.md`
* `docs/testing-strategy.md`

Cover:

* Core entities
* Role permissions
* REST APIs
* Order lifecycle
* Stock overselling prevention
* Delivery partner assignment contention
* Atomic order placement with payment
* Async notification fan-out
* Ratings and reviews
* Unit and integration testing approach

### Output Used

* Initial system design documentation
* Core entity identification
* API inventory
* Testing strategy

### Manual Decisions

* Single restaurant per order
* Online payments only
* No scheduled deliveries
* No refunds/cancellations after delivery

---

## Prompt 2: Assumptions and Scope

### Tool

Cursor Chat

### Prompt

Based on `docs/requirements.md`, identify all implicit assumptions required to keep the assignment manageable while still demonstrating strong engineering skills.

For each assumption:

* Explain the rationale
* Mention the trade-off
* Indicate future extensibility

Do not generate code.

### Output Used

* Assumptions document

### Manual Decisions

* One delivery partner per order
* Fixed delivery fee
* No geo-location tracking
* No coupon support

---

## Prompt 3: Database Design

### Tool

Cursor Chat

### Prompt

Based on the requirements and assumptions, propose:

1. Domain entities
2. Entity relationships
3. Relational database schema
4. Foreign keys
5. Indexes
6. Enum types
7. Order state transitions
8. Role-based access model

Generate `docs/database-design.md` only.

### Output Used

* Database schema
* Relationship mapping
* Index recommendations

### Manual Decisions

* Separate payment entity
* Separate delivery assignment entity
* Version column for optimistic locking

---

## Prompt 4: API Design

### Tool

Cursor Chat

### Prompt

Design REST APIs for all user roles.

Include:

* HTTP method
* Endpoint
* Request payload
* Response payload
* Validation rules
* Error responses
* Authorization rules

Roles:

* ADMIN
* RESTAURANT_OWNER
* CUSTOMER
* DELIVERY_PARTNER

Generate `docs/api-design.md`.

### Output Used

* API contract definitions

### Manual Decisions

* Resource naming conventions
* Endpoint grouping strategy

---

## Prompt 5: Concurrency and Transactions

### Tool

Cursor Chat

### Prompt

Recommend transaction and concurrency strategies for:

1. Preventing inventory overselling
2. Preventing multiple delivery partners from accepting the same order
3. Atomic order placement with payment
4. Asynchronous notifications

Explain trade-offs and recommend implementation approaches using Spring Boot and JPA.

### Output Used

* Concurrency strategy documentation

### Manual Decisions

* Pessimistic locking for menu inventory
* Optimistic locking for delivery assignment
* Single transaction for order placement
* Spring events for notifications

---

## Prompt 6: Project Scaffolding

### Tool

Cursor Chat

### Prompt

Generate a Spring Boot project structure using:

* Java 21
* Spring Boot 3
* Spring Data JPA
* Spring Security
* PostgreSQL
* Flyway
* Lombok
* Validation
* JUnit 5
* Mockito

Create only:

* Package structure
* Configuration files
* `pom.xml`

Do not generate business logic.

### Output Used

* Initial project structure

### Manual Decisions

* Package organization
* Naming conventions

---

## Prompt 7: Security and RBAC

### Tool

Cursor Chat

### Prompt

Implement basic Spring Security role-based access control for roles:

* ADMIN
* RESTAURANT_OWNER
* CUSTOMER
* DELIVERY_PARTNER

Requirements:

* Protect APIs based on roles
* Use simple authentication suitable for an assignment
* Keep implementation lightweight
* Avoid OAuth, SSO, and MFA

### Output Used

* Security configuration
* Role-based authorization

### Manual Decisions

* Authentication approach
* Endpoint authorization rules

---

## Prompt 8: Entity Modeling

### Tool

Cursor Chat

### Prompt

Create JPA entities and repositories based on `docs/database-design.md`.

Include:

* User
* City
* Restaurant
* MenuItem
* Order
* OrderItem
* Payment
* DeliveryPartner
* DeliveryAssignment
* Review

Requirements:

* Use enums for statuses
* Use JPA relationships
* Include validation annotations
* Add optimistic locking where appropriate

Do not implement business logic.

### Output Used

* Entity classes
* Repository interfaces

### Manual Decisions

* Cascade strategies
* Fetch strategies

---

## Prompt 9: Admin APIs

### Tool

Cursor Chat

### Prompt

Implement admin APIs for managing:

* Cities
* Restaurants
* Delivery partners

Generate:

* DTOs
* Services
* Controllers
* Validation
* Error handling
* Tests

### Output Used

* Admin management flows

### Manual Decisions

* Validation rules
* Error response format

---

## Prompt 10: Restaurant and Menu Management

### Tool

Cursor Chat

### Prompt

Implement restaurant owner APIs for:

* Menu item creation
* Menu item updates
* Inventory updates
* Order acceptance
* Order rejection

Include:

* Role checks
* Validation
* Error handling

### Output Used

* Restaurant management functionality

### Manual Decisions

* Inventory update rules

---

## Prompt 11: Customer Browse APIs

### Tool

Cursor Chat

### Prompt

Implement customer browse APIs:

* List cities
* List restaurants by city
* List menu items by restaurant

Requirements:

* Pagination support
* Filtering support where appropriate

### Output Used

* Browse functionality

### Manual Decisions

* Pagination defaults

---

## Prompt 12: Order Placement

### Tool

Cursor Chat

### Prompt

Implement customer order placement.

Requirements:

* Single restaurant per order
* Order placement must happen inside one transaction
* Lock menu item rows using pessimistic locking
* Prevent stock overselling
* Deduct stock
* Create order and order items
* Create payment record
* Roll back everything if payment fails
* Publish asynchronous notification events after successful order placement

### Output Used

* Order placement workflow

### Manual Decisions

* Transaction boundaries
* Locking strategy

---

## Prompt 13: Delivery Assignment

### Tool

Cursor Chat

### Prompt

Implement delivery partner assignment.

Requirements:

* Multiple delivery partners may attempt to accept the same order simultaneously
* Use optimistic locking or conditional updates
* Ensure only one partner succeeds
* Return appropriate error responses when assignment is already taken

### Output Used

* Delivery assignment workflow

### Manual Decisions

* Optimistic locking using version column

---

## Prompt 14: Order Lifecycle

### Tool

Cursor Chat

### Prompt

Implement order lifecycle updates:

* PLACED
* ACCEPTED
* PREPARING
* OUT_FOR_DELIVERY
* DELIVERED

Requirements:

* Validate allowed transitions
* Reject invalid transitions
* Publish asynchronous notifications after status changes

### Output Used

* Order state machine

### Manual Decisions

* Allowed transition rules

---

## Prompt 15: Ratings and Reviews

### Tool

Cursor Chat

### Prompt

Implement ratings and reviews.

Requirements:

* Only customers can review delivered orders
* One review per order
* Rating must be between 1 and 5

Include:

* Validation
* Error handling
* Tests

### Output Used

* Review functionality

### Manual Decisions

* Review edit policy

---

## Prompt 16: Unit Tests

### Tool

Cursor Chat

### Prompt

Generate unit tests for:

* Order placement
* Stock validation
* Invalid order status transitions
* Delivery assignment already taken
* Review validation

### Output Used

* Unit tests

### Manual Decisions

* Test coverage thresholds

---

## Prompt 17: Integration Tests

### Tool

Cursor Chat

### Prompt

Add integration tests using H2 for:

* Successful order placement
* Concurrent orders should not oversell stock
* Multiple delivery partners accepting the same order should allow only one success
* Unauthorized role access should be rejected

### Output Used

* Integration tests

### Manual Decisions

* Concurrency test scenarios

---

## Prompt 18: README Generation

### Tool

Cursor Chat

### Prompt

Generate `README.md` for this project.

Include:

* Problem summary
* Assumptions
* Tech stack and reasoning
* Architecture overview
* Database design summary
* API overview
* Concurrency handling
* Asynchronous notification approach
* Testing strategy
* Local setup instructions
* AI workflow summary
* Future improvements

### Output Used

* README structure

### Manual Decisions

* Final documentation wording
