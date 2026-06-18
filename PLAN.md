# PLAN.md

## Approach

I used AI to assist with planning, scaffolding, testing, and documentation, while keeping ownership of architecture and implementation decisions.

## Development Phases

1. Requirement analysis
2. Assumptions and scope definition
3. Database schema design
4. API design
5. Spring Boot implementation
6. Concurrency handling
7. Unit and integration testing
8. README and final documentation

## Human-Owned Decisions

- Spring Boot monolith
- Real relational database persistence using JPA
- Pessimistic locking for menu stock
- Optimistic locking for delivery assignment
- Spring events for async notification fan-out
- No HashMap/in-memory maps as source of truth