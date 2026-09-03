# E-Commerce Microservices — Architecture & Implementation Plan

## 1. Project Goal

Build a small but production-inspired e-commerce platform using multiple independent services.

The project is primarily for learning and practicing:

- Microservices architecture
- REST APIs
- Event-driven architecture
- RabbitMQ
- Redis
- Database-per-service
- Docker
- Authentication
- Async processing
- Distributed transactions
- Idempotency
- Retry mechanisms
- Dead Letter Queues
- Observability

## 2. Technology Stack

### Frontend

- Nuxt.js
- Vue.js

### Backend

- Laravel
- Spring Boot
- FastAPI

### Infrastructure

- Nginx
- RabbitMQ
- Redis
- PostgreSQL
- Mailpit
- Docker Compose

### Future

- Prometheus
- Grafana
- OpenTelemetry
- Jaeger
- CI/CD
- Kubernetes

---

# 3. Recommended Repository Structure

```text
ecommerce-microservices/
│
├── docs/
│   ├── 00-project-overview.md
│   ├── 01-architecture.md
│   ├── 02-service-boundaries.md
│   ├── 03-communication.md
│   ├── 04-database-design.md
│   ├── 05-event-driven-architecture.md
│   ├── 06-redis-strategy.md
│   ├── 07-rabbitmq-strategy.md
│   ├── 08-authentication.md
│   ├── 09-order-workflow.md
│   ├── 10-inventory-workflow.md
│   ├── 11-notification-workflow.md
│   ├── 12-payment-workflow.md
│   ├── 13-idempotency.md
│   ├── 14-retry-and-dlq.md
│   ├── 15-observability.md
│   ├── 16-docker-and-local-development.md
│   └── 17-production-considerations.md
│
├── frontend/
│   └── ecommerce-web/          # Nuxt.js
│
├── services/
│   ├── auth-service/           # Laravel
│   ├── product-service/        # Spring Boot
│   ├── order-service/          # Laravel
│   ├── inventory-service/      # Spring Boot
│   └── notification-service/   # FastAPI
│
├── infrastructure/
│   ├── nginx/
│   ├── rabbitmq/
│   ├── redis/
│   ├── mailpit/
│   ├── postgres/
│   └── monitoring/
│
├── docker-compose.yml
└── README.md
```

---

# 4. High-Level Architecture

```text
                         ┌──────────────────┐
                         │    Nuxt.js       │
                         │    Frontend      │
                         └────────┬─────────┘
                                  │
                                  ▼
                         ┌──────────────────┐
                         │      Nginx       │
                         │   API Gateway    │
                         └────────┬─────────┘
                                  │
              ┌───────────────────┼───────────────────┐
              │                   │                   │
              ▼                   ▼                   ▼
       ┌────────────┐      ┌────────────┐      ┌────────────┐
       │    Auth    │      │  Product   │      │   Order    │
       │   Laravel  │      │ Spring Boot│      │   Laravel  │
       └─────┬──────┘      └─────┬──────┘      └─────┬──────┘
             │                   │                   │
             ▼                   ▼                   ▼
          auth_db             product_db           order_db
                                 │                   │
                                 │                   ▼
                                 │              ┌───────────┐
                                 │              │ RabbitMQ  │
                                 │              └─────┬─────┘
                                 │                    │
                                 │          ┌─────────┴──────────┐
                                 │          │                    │
                                 │          ▼                    ▼
                                 │   ┌──────────────┐     ┌──────────────┐
                                 │   │  Inventory   │     │ Notification │
                                 │   │ Spring Boot  │     │   FastAPI    │
                                 │   └──────┬───────┘     └──────┬───────┘
                                 │          │                    │
                                 │          ▼                    ▼
                                 │      inventory_db           Mailpit
                                 │
                                 ▼
                              Redis
```

## Core Architecture Principles

1. Each service owns its own database.
2. Services communicate through REST APIs or events.
3. RabbitMQ is used for asynchronous communication.
4. Redis is used for caching, rate limiting, locking, and temporary data.
5. Services must never directly access another service's database.
6. Each service should be independently deployable.
7. Events should be idempotently processed.
8. Start simple and introduce advanced distributed-system patterns progressively.

---

# 5. Service Boundaries

## Auth Service

**Framework:** Laravel

### Responsibilities

- User registration
- Login
- Logout
- Authentication
- Token management
- User profile
- Roles and permissions

### Database

```text
auth_db

users
roles
permissions
tokens
```

---

## Product Service

**Framework:** Spring Boot

### Responsibilities

- Products
- Categories
- Product variants
- Product pricing
- Product status
- Product listing
- Product details

### Database

```text
product_db

products
categories
variants
```

### Redis

Use Redis for:

- Product detail caching
- Product listing caching
- Frequently accessed categories

---

## Order Service

**Framework:** Laravel

### Responsibilities

- Cart
- Cart items
- Orders
- Order items
- Order status
- Customer order history

### Database

```text
order_db

carts
cart_items
orders
order_items
```

### Publishes

- OrderCreated
- OrderCancelled
- OrderCompleted

### Consumes

- StockReserved
- StockReservationFailed
- PaymentCompleted
- PaymentFailed

---

## Inventory Service

**Framework:** Spring Boot

### Responsibilities

- Product stock
- Stock reservation
- Stock release
- Stock movements
- Inventory availability

### Database

```text
inventory_db

inventory
stock_reservations
stock_movements
```

### Consumes

- OrderCreated
- OrderCancelled

### Publishes

- StockReserved
- StockReservationFailed
- StockReleased

---

## Notification Service

**Framework:** FastAPI

### Responsibilities

- Email notifications
- Email templates
- Notification processing

### Consumes

- OrderCreated
- PaymentCompleted
- OrderCancelled

### Development Email

Use Mailpit as the local SMTP server.

---

# 6. Service Communication

There are two primary communication styles.

## Synchronous Communication

Use REST when the caller needs an immediate response.

Example:

```text
Order Service
     |
     | GET /products/123
     ▼
Product Service
     |
     ▼
Product information
```

Use synchronous communication for:

- Product information
- User information
- Availability checks
- Requests requiring an immediate response

---

## Asynchronous Communication

Use RabbitMQ when the operation can happen asynchronously.

Example:

```text
Order Service
     |
     | OrderCreated
     ▼
RabbitMQ
     |
     ├──────────────► Inventory Service
     |
     └──────────────► Notification Service
```

Use asynchronous communication for:

- Emails
- Notifications
- Inventory updates
- Analytics
- Background processing
- Long-running operations

---

# 7. Database Architecture

Each service owns its database.

```text
Auth Service
    |
    └── auth_db

Product Service
    |
    └── product_db

Order Service
    |
    └── order_db

Inventory Service
    |
    └── inventory_db
```

## Important Rule

A service must **never directly query another service's database**.

### Bad

```text
Order Service
      |
      ▼
Product Database
```

### Good

```text
Order Service
      |
      ▼
Product API
```

or:

```text
Product Service
      |
      ▼
Product Events
      |
      ▼
Order Service
```

For the initial project, PostgreSQL can be used for all services to keep infrastructure simple.

---

# 8. Event-Driven Architecture

An event represents something that already happened.

Examples:

```text
OrderCreated
OrderCancelled
OrderCompleted

StockReserved
StockReservationFailed
StockReleased

PaymentInitiated
PaymentCompleted
PaymentFailed
```

## Example

```text
Order Service
     |
     | OrderCreated
     ▼
RabbitMQ
     |
     ├──────────────► Inventory Service
     |
     └──────────────► Notification Service
```

The Order Service does not need to know which services consume the event.

## Event Format

Use a consistent event envelope:

```json
{
  "event_id": "uuid",
  "event_type": "OrderCreated",
  "occurred_at": "2026-09-02T10:00:00Z",
  "source": "order-service",
  "version": 1,
  "data": {
    "order_id": 1001,
    "user_id": 50,
    "total": 1500
  }
}
```

### Event Rules

Every event should ideally contain:

- `event_id`
- `event_type`
- `occurred_at`
- `source`
- `version`
- `data`

---

# 9. RabbitMQ Strategy

RabbitMQ will be the primary asynchronous communication mechanism.

## Suggested Exchanges

```text
order.events
inventory.events
payment.events
```

## Order Events

```text
OrderCreated
OrderCancelled
OrderCompleted
```

## Inventory Events

```text
StockReserved
StockReservationFailed
StockReleased
```

## Payment Events

```text
PaymentInitiated
PaymentCompleted
PaymentFailed
```

## Example Routing

```text
                         RabbitMQ

                      order.events
                           |
             ┌─────────────┴─────────────┐
             │                           │
             ▼                           ▼
 inventory.order-created      notification.order-created
             │                           │
             ▼                           ▼
     Inventory Service          Notification Service
```

---

# 10. Redis Strategy

Redis should solve specific problems rather than simply being included because it is popular.

## Use Case 1: Product Cache

```text
Request
   |
   ▼
Redis
   |
   ├── HIT ──────► Return cached product
   |
   └── MISS
        |
        ▼
     Database
        |
        ▼
      Redis
        |
        ▼
      Return
```

Example key:

```text
product:123
```

## Use Case 2: Rate Limiting

Example:

```text
user:123:requests
```

Track request counts within a time window.

## Use Case 3: Distributed Locks

Later, use Redis locks for concurrency-sensitive operations such as inventory reservation.

Example:

```text
lock:product:123
```

## Use Case 4: Temporary Data

Redis can be used for short-lived data where appropriate.

---

# 11. Authentication

Authentication should be centralized in the Auth Service.

```text
Nuxt Frontend
     |
     ▼
Nginx
     |
     ▼
Auth Service
     |
     ▼
Authentication Token
```

The frontend sends:

```http
Authorization: Bearer <token>
```

The authenticated user can then be identified across services.

The Auth Service owns:

- Users
- Credentials
- Roles
- Permissions
- Authentication tokens

---

# 12. Order Workflow

## Basic Order Creation

```text
Customer
   |
   ▼
Create Order
   |
   ▼
Order Service
   |
   ▼
Create PENDING order
   |
   ▼
Publish OrderCreated
   |
   ▼
RabbitMQ
   |
   ├──────────► Inventory Service
   |
   └──────────► Notification Service
```

## Initial Order States

```text
PENDING
STOCK_RESERVED
PAYMENT_PENDING
PAID
CONFIRMED
CANCELLED
```

A later version can introduce a more complete state machine.

---

# 13. Inventory Workflow

The Inventory Service owns stock and reservations.

## Flow

```text
OrderCreated
     |
     ▼
Inventory Service
     |
     ▼
Check stock
     |
     ├── Insufficient
     │       |
     │       ▼
     │ StockReservationFailed
     │
     └── Available
             |
             ▼
        Reserve stock
             |
             ▼
        StockReserved
```

## Future Improvements

Practice:

- Database transactions
- Optimistic locking
- Pessimistic locking
- Redis distributed locks
- Stock reservation expiration
- Stock release
- Stock movement history

---

# 14. Notification Workflow

```text
OrderCreated
      |
      ▼
RabbitMQ
      |
      ▼
FastAPI Notification Service
      |
      ▼
Email
      |
      ▼
Mailpit
```

Mailpit provides a local email inbox for development.

In production, the SMTP provider can later be replaced with a provider such as:

- Amazon SES
- SendGrid
- Mailgun
- Other SMTP providers

---

# 15. Payment Service

Payment should be introduced after the core system works.

**Framework:** Spring Boot

## Responsibilities

- Payment creation
- Payment status
- Payment provider integration
- Payment webhook handling

## Events

```text
PaymentInitiated
PaymentCompleted
PaymentFailed
```

## Example

```text
Order
  |
  ▼
Inventory
  |
  ▼
Payment
  |
  ▼
PaymentCompleted
  |
  ▼
Order Confirmation
```

A test payment provider such as Stripe test mode can be introduced later.

---

# 16. Saga-Style Workflow

Once Order, Inventory, and Payment are separate services, distributed transactions become a problem.

You cannot use one database transaction across all services.

Instead:

```text
Create Order
     |
     ▼
Reserve Inventory
     |
     ▼
Process Payment
     |
     ▼
Confirm Order
```

If payment fails:

```text
PaymentFailed
     |
     ▼
Release Inventory
     |
     ▼
Cancel Order
```

This gives the project a practical introduction to Saga-style distributed workflows and compensation.

---

# 17. Idempotency

RabbitMQ can deliver a message more than once.

For example:

```text
OrderCreated
OrderCreated
```

The Inventory Service must not reserve stock twice.

## Processed Events

Create a table such as:

```text
processed_events

event_id
consumer
processed_at
```

## Processing Logic

```text
Receive Event
     |
     ▼
Already processed?
     |
     ├── YES ──► Ignore
     |
     └── NO
          |
          ▼
       Process
          |
          ▼
    Mark processed
```

Implement this for at least one RabbitMQ consumer before expanding the pattern to other services.

---

# 18. Retry and Dead Letter Queue

If a service is unavailable, the message should not simply disappear.

Example:

```text
OrderCreated
      |
      ▼
Notification Queue
      |
      ▼
Notification Service
      |
      ├── SUCCESS
      |
      └── FAILURE
            |
            ▼
          Retry
            |
            ▼
          Retry
            |
            ▼
          Retry
            |
            ▼
      Dead Letter Queue
```

Practice:

- Retry count
- Exponential backoff
- Dead Letter Exchange
- Dead Letter Queue
- Failed message inspection

---

# 19. Observability

Add observability after the core application works.

## Logging

Each service should produce structured logs.

Useful fields:

```text
service
request_id
event_id
user_id
timestamp
```

## Metrics

Use Prometheus to track:

- Request count
- Response time
- Error count
- Queue size
- Failed jobs
- Service health

## Dashboard

Use Grafana.

## Distributed Tracing

Use:

```text
OpenTelemetry
      |
      ▼
    Jaeger
```

The goal is to trace:

```text
POST /orders
      |
      ▼
Nginx
      |
      ▼
Order Service
      |
      ▼
RabbitMQ
      |
      ├──────► Inventory
      |
      └──────► Notification
```

---

# 20. Docker and Local Development

Everything should run locally through Docker Compose.

## Infrastructure

Docker Compose should eventually run:

- Nginx
- RabbitMQ
- Redis
- PostgreSQL
- Mailpit
- Monitoring tools

## Application Services

- Auth Service
- Product Service
- Order Service
- Inventory Service
- Notification Service
- Frontend

The target experience should eventually be:

```bash
docker compose up -d
```

and the entire local environment should start.

---

# 21. Development Phases

## Phase 1 — Repository and Docker

Create:

```text
frontend/
services/
infrastructure/
docs/
docker-compose.yml
```

Start:

```text
PostgreSQL
Redis
RabbitMQ
Mailpit
Nginx
```

Goal: get the infrastructure running before implementing complex business logic.

---

## Phase 2 — Auth Service

Build the Laravel Auth Service.

Implement:

```text
Register
Login
Logout
Profile
```

Use PostgreSQL.

---

## Phase 3 — Product Service

Build the Spring Boot Product Service.

Implement:

```text
Category CRUD
Product CRUD
Product listing
Product details
```

Then introduce Redis caching for frequently accessed product data.

---

## Phase 4 — Nuxt Frontend

Build a simple Nuxt frontend.

Pages:

```text
Home
Products
Product Details
Login
Register
Cart
Orders
```

Keep the UI simple. The main goal is practicing service communication.

---

## Phase 5 — Order Service

Build the Laravel Order Service.

Implement:

```text
Cart
Cart Items
Create Order
Order Details
Order History
```

Initially, make the basic workflow work synchronously.

---

## Phase 6 — RabbitMQ

Introduce RabbitMQ.

Implement the first event:

```text
OrderCreated
```

Flow:

```text
Order Service
     |
     ▼
RabbitMQ
     |
     ▼
Notification Service
```

---

## Phase 7 — FastAPI Notification Service

Build the FastAPI Notification Service.

Flow:

```text
OrderCreated
      |
      ▼
RabbitMQ
      |
      ▼
FastAPI
      |
      ▼
Mailpit
```

Verify that an order automatically creates an email visible in Mailpit.

---

## Phase 8 — Inventory Service

Build the Spring Boot Inventory Service.

Flow:

```text
OrderCreated
      |
      ▼
RabbitMQ
      |
      ▼
Inventory Service
      |
      ▼
Reserve Stock
      |
      ▼
StockReserved
```

---

## Phase 9 — Order State Management

Connect the services.

Example:

```text
Create Order
     |
     ▼
PENDING
     |
     ▼
OrderCreated
     |
     ▼
Inventory
     |
     ▼
StockReserved
     |
     ▼
READY_FOR_PAYMENT
```

---

## Phase 10 — Failure Handling

Intentionally stop services and test failure scenarios.

Implement:

```text
Retry
Dead Letter Queue
Failed message inspection
```

---

## Phase 11 — Idempotency

Send duplicate events intentionally.

For example:

```text
OrderCreated
OrderCreated
```

Verify that:

- Stock isn't reserved twice.
- An email isn't accidentally sent twice.
- Duplicate events don't corrupt state.

Implement event IDs and processed-event tracking.

---

## Phase 12 — Advanced Redis

After basic caching works, experiment with:

```text
Product caching
Rate limiting
Distributed locks
Temporary data
Cache invalidation
```

Then test inventory concurrency.

---

## Phase 13 — Payment

Add the Payment Service.

Implement:

```text
Order
  ↓
Inventory
  ↓
Payment
  ↓
Order Confirmation
```

Also implement failure compensation.

---

## Phase 14 — Observability

Add:

```text
Prometheus
Grafana
OpenTelemetry
Jaeger
```

Make requests and asynchronous events traceable across services.

---

# 22. Recommended Learning Levels

## Level 1 — Microservices Fundamentals

Learn and implement:

```text
Microservices
REST
Docker
Nginx
Database per service
Service boundaries
```

---

## Level 2 — Event-Driven Architecture

Learn and implement:

```text
RabbitMQ
Exchanges
Queues
Routing keys
Events
Consumers
Redis
Async processing
Mailpit
```

---

## Level 3 — Distributed Systems

Learn and implement:

```text
Idempotency
Retries
Dead Letter Queues
Distributed locks
Saga
Eventual consistency
Compensation
```

---

## Level 4 — Production Engineering

Learn and implement:

```text
Prometheus
Grafana
OpenTelemetry
Jaeger
CI/CD
Health checks
Horizontal scaling
Kubernetes
Cloud deployment
```

---

# 23. Final Target Architecture

```text
                         ┌───────────────────┐
                         │      Nuxt.js      │
                         │     Frontend      │
                         └─────────┬─────────┘
                                   │
                                   ▼
                         ┌───────────────────┐
                         │       Nginx       │
                         │    API Gateway    │
                         └─────────┬─────────┘
                                   │
             ┌─────────────────────┼─────────────────────┐
             │                     │                     │
             ▼                     ▼                     ▼
       ┌────────────┐       ┌────────────┐       ┌────────────┐
       │    Auth    │       │  Product   │       │   Order    │
       │   Laravel  │       │Spring Boot │       │   Laravel  │
       └─────┬──────┘       └─────┬──────┘       └─────┬──────┘
             │                    │                    │
             ▼                    ▼                    ▼
          auth_db             product_db            order_db
                                  │                    │
                                  │                    ▼
                                  │              ┌────────────┐
                                  │              │  RabbitMQ  │
                                  │              └──────┬─────┘
                                  │                     │
                                  │         ┌───────────┴──────────┐
                                  │         │                      │
                                  │         ▼                      ▼
                                  │  ┌──────────────┐       ┌──────────────┐
                                  │  │  Inventory   │       │ Notification │
                                  │  │ Spring Boot  │       │   FastAPI    │
                                  │  └──────┬───────┘       └──────┬───────┘
                                  │         │                      │
                                  │         ▼                      ▼
                                  │   inventory_db               Mailpit
                                  │
                                  ▼
                               ┌───────┐
                               │ Redis │
                               └───────┘


                  ┌──────────────────────────────────┐
                  │          Observability            │
                  │                                  │
                  │ Prometheus │ Grafana │ OpenTelemetry │
                  │                         │        │
                  │                       Jaeger     │
                  └──────────────────────────────────┘
```

---

# 24. Important Architecture Rule

Do not create services simply because you want to use multiple frameworks.

The business boundary comes first.

For this project:

```text
Auth
    → Laravel

Product
    → Spring Boot

Order
    → Laravel

Inventory
    → Spring Boot

Notification
    → FastAPI

Frontend
    → Nuxt.js
```

Each technology has a meaningful responsibility.

The objective is not simply:

> "We used Laravel, Spring Boot, FastAPI, Redis and RabbitMQ."

The objective is:

> "We understand why each technology exists, what problem it solves, and how independent services behave in a distributed system."

---

# 25. Suggested Next Step

Start with **Phase 1 only**.

Do not build all services immediately.

First create:

```text
ecommerce-microservices/
├── docs/
├── frontend/
├── services/
└── infrastructure/
```

Then get these working:

```text
Docker Compose
PostgreSQL
Redis
RabbitMQ
Mailpit
Nginx
```

Once the infrastructure is healthy, create the Laravel Auth Service.

From there, follow the phases sequentially.

This approach will let the architecture grow naturally while giving you practical experience with each microservice concept.
