The Project
A food delivery order management system at scale with multiple restaurants across cities, menu
management per restaurant, customer order placement, the order lifecycle (placed → accepted
→ preparing → out-for-delivery → delivered), and delivery-partner assignment. Concurrent
orders for the same menu item should not oversell limited stock, and partner assignment should
handle multiple partners contending for the same order. Order placement must atomically reflect
item stock, order state, and payment. Status updates should fan out asynchronously to
customer, restaurant, and delivery partner without blocking the calling flow. Ratings and reviews
after delivery should be supported.
Roles: admin (manage cities, restaurants, and delivery partners), restaurant owner (manage
menu and accept or reject orders), customer (browse, order, track, rate), and delivery partner
(accept assignments and update status).

Instructions
Framing
The Product Requirement above is intentionally open-ended. You own the scoping decisions —
which entities to model, which APIs to expose, which edge cases to handle, and what to leave
out. Your interpretation of the requirement and the features you choose to build are themselves
part of what is being evaluated. You are encouraged to interpret the requirement generously and
submit a feature-rich solution — both the breadth and the depth of the features you build
contribute to the evaluation. Document every meaningful assumption in the README.md and
explain your reasoning in the recorded video.
In Scope
The following are expected in your submission:
REST APIs covering the core flows
Persistence to a database of your choice
Basic role-based access control for the roles defined in the requirement

Input validation and error handling
Unit & Integration Tests for the core flows
Out of Scope
Do not spend time on:
UI or frontend
Deployment, containerization, or CI/CD
Distributed systems or microservices
Advanced authentication (OAuth, SSO, MFA)
Production-grade observability, monitoring, or alerting