# E-Commerce Features & Microservices Communication Plan

## Purpose

This document defines the e-commerce features we will build and maps each feature to the responsible service, database, cache, queue, and communication method.

The goal is to use the project to practice:

- Microservices
- REST APIs
- RabbitMQ
- Redis
- Background jobs
- Database-per-service
- Event-driven architecture
- Authentication
- Caching
- Inventory reservation
- Payment workflows
- Notifications
- Idempotency
- Retry and Dead Letter Queues
- Distributed locking
- Eventual consistency
- Saga-style workflows
- Observability

---

# 1. Services

| Service | Technology | Responsibility |
|---|---|---|
| Frontend | Nuxt.js / Vue.js | Customer and admin UI |
| API Gateway | Nginx | Single entry point and routing |
| Auth Service | Laravel | Authentication, users, roles |
| Product Service | Spring Boot | Products, categories, pricing |
| Order Service | Laravel | Cart, checkout, orders |
| Inventory Service | Spring Boot | Stock and reservations |
| Notification Service | FastAPI | Email and notifications |
| Payment Service | Spring Boot | Payments |
| Search Service | FastAPI | Product search |
| RabbitMQ | Infrastructure | Async communication |
| Redis | Infrastructure | Cache, rate limiting, locks |
| PostgreSQL | Infrastructure | Service databases |
| Mailpit | Infrastructure | Local email testing |

---

# 2. Feature Map

The main e-commerce features will be:

```text
1. Authentication
2. User Profile
3. Product Catalog
4. Categories
5. Product Search
6. Product Details
7. Cart
8. Checkout
9. Inventory
10. Order Management
11. Payment
12. Order Notifications
13. Admin Product Management
14. Admin Inventory Management
15. Admin Order Management
16. Background Jobs
17. Caching
18. Rate Limiting
19. Event Processing
20. Failure Handling
21. Observability
```

---

# 3. Feature-to-Service Overview

| Feature | Main Service | Communication | Redis | RabbitMQ | Background Job |
|---|---|---|---|---|---|
| Registration | Auth | REST | Optional | No | No |
| Login | Auth | REST | Optional | No | No |
| User Profile | Auth | REST | Optional | UserUpdated | No |
| Product Listing | Product | REST | Yes | No | No |
| Product Details | Product | REST | Yes | No | No |
| Product Search | Search | REST | Optional | ProductUpdated | Yes/Async |
| Category Management | Product | REST | Yes | CategoryUpdated | No |
| Cart | Order | REST | Optional | No | No |
| Checkout | Order | REST + Events | Yes | Yes | Yes |
| Stock Reservation | Inventory | Event | Yes | Yes | No |
| Order Creation | Order | REST + Events | Optional | Yes | Yes |
| Payment | Payment | REST + Events | Optional | Yes | Yes |
| Order Confirmation | Notification | Event | Optional | Yes | Yes |
| Admin Orders | Order | REST | Optional | No | No |
| Admin Inventory | Inventory | REST | Optional | No | No |
| Email | Notification | Event | Optional | Yes | Yes |
| Retry | Consumers | RabbitMQ | Optional | Yes | Yes |
| Rate Limiting | Gateway/Services | REST | Yes | No | No |
| Distributed Lock | Inventory | Internal | Yes | No | No |
| Observability | All | Internal | No | No | No |

---

# 4. Authentication

## Features

Customer can:

- Register
- Login
- Logout
- View profile
- Update profile
- Reset password

Admin can:

- Login
- Use role-based access

## Service

```text
Auth Service
    Laravel
```

## Flow

```text
Nuxt
  |
  v
Nginx
  |
  v
Auth Service
  |
  v
Auth DB
```

Communication:

```text
Frontend -> REST -> Auth Service
```

No RabbitMQ is needed for the basic login operation because the customer needs an immediate response.

---

# 5. User Profile

## Features

- Update name
- Update phone
- Manage address
- Update profile information

## Flow

```text
Nuxt
  |
  v
Nginx
  |
  v
Auth Service
  |
  v
Auth DB
```

When important profile information changes:

```text
Auth Service
     |
     | UserUpdated
     v
RabbitMQ
     |
     +--------> Order Service
     |
     +--------> Notification Service
```

This lets other services react without accessing the Auth database directly.

---

# 6. Product Catalog

## Customer Features

- Product listing
- Product details
- Categories
- Product variants
- Price
- Product status
- Filtering
- Sorting

## Flow

```text
Nuxt
  |
  v
Nginx
  |
  v
Product Service
  |
  +------> Redis
  |
  +------> Product DB
```

Communication:

```text
Frontend -> REST -> Product Service
```

---

# 7. Product Caching

Product details are a good Redis use case.

## First Request

```text
GET /products/123
        |
        v
Product Service
        |
        v
      Redis
        |
        +---- MISS
               |
               v
          Product DB
               |
               v
             Redis
               |
               v
            Response
```

## Subsequent Request

```text
GET /products/123
        |
        v
Product Service
        |
        v
      Redis
        |
        +---- HIT
               |
               v
            Response
```

Example keys:

```text
product:123
product:124
category:10
```

---

# 8. Product Management

Admin features:

- Create product
- Update product
- Deactivate product
- Update price
- Manage categories
- Manage variants
- Manage images

## Flow

```text
Admin Nuxt
    |
    v
Nginx
    |
    v
Product Service
    |
    v
Product DB
```

After changes, the Product Service can publish:

```text
ProductCreated
ProductUpdated
ProductDeleted
PriceUpdated
CategoryUpdated
```

These events can be consumed by:

- Search Service
- Notification Service
- Analytics Service
- Other future services

---

# 9. Product Search

Search should be independent from the Product Service.

```text
Nuxt
  |
  v
Nginx
  |
  v
Search Service
  |
  v
Search Index
```

## Updating Search

```text
Product Service
      |
      | ProductCreated
      | ProductUpdated
      v
RabbitMQ
      |
      v
Search Service
      |
      v
Update Search Index
```

This introduces asynchronous synchronization between services.

The Product database remains the source of truth for product information.

---

# 10. Cart

## Features

- Add product
- Remove product
- Change quantity
- View cart
- Clear cart

## Service

```text
Order Service
Laravel
```

## Flow

```text
Nuxt
  |
  v
Nginx
  |
  v
Order Service
  |
  +------> Product Service
  |
  +------> Redis / Order DB
```

When adding an item:

```text
Order Service
      |
      | GET /products/123
      v
Product Service
```

The Order Service does not directly access the Product database.

---

# 11. Cart with Redis

Redis can be used for temporary cart data.

Example:

```text
cart:user:100
```

Flow:

```text
Customer
   |
   v
Order Service
   |
   v
Redis
```

However, once checkout starts, the final order must be persisted in the Order database.

Redis should not be the only source of truth for completed orders.

---

# 12. Checkout

Checkout connects multiple services.

Customer submits:

- Cart
- Shipping address
- Payment method

## Initial Flow

```text
Nuxt
  |
  v
Order Service
  |
  +------> Product Service
  |
  +------> Inventory Service
  |
  v
Create Order
```

The advanced version will use RabbitMQ for the distributed workflow.

---

# 13. Order Creation

## Step 1

Customer submits checkout.

```text
Nuxt
  |
  v
Order Service
```

## Step 2

Order Service creates:

```text
Order #1001
Status = PENDING
```

## Step 3

Order Service publishes:

```text
OrderCreated
```

## Step 4

RabbitMQ distributes the event.

```text
Order Service
      |
      v
RabbitMQ
      |
      +------> Inventory Service
      |
      +------> Notification Service
```

---

# 14. OrderCreated Event

Example:

```json
{
  "event_id": "uuid",
  "event_type": "OrderCreated",
  "source": "order-service",
  "version": 1,
  "occurred_at": "2026-09-04T10:00:00Z",
  "data": {
    "order_id": 1001,
    "user_id": 50,
    "items": [
      {
        "product_id": 123,
        "quantity": 2,
        "price": 750
      }
    ],
    "total": 1500
  }
}
```

The `event_id` is important for idempotency.

---

# 15. Inventory Reservation

Inventory Service receives:

```text
OrderCreated
```

Flow:

```text
RabbitMQ
    |
    v
Inventory Service
    |
    v
Check Stock
    |
    +----------------------+
    |                      |
 Available              Unavailable
    |                      |
    v                      v
Reserve Stock       StockReservationFailed
    |
    v
StockReserved
```

Inventory owns:

```text
inventory
stock_reservations
stock_movements
```

---

# 16. Successful Inventory Reservation

```text
Inventory Service
      |
      | StockReserved
      v
RabbitMQ
      |
      v
Order Service
```

Order status changes:

```text
PENDING
   |
   v
STOCK_RESERVED
```

Then the order can proceed toward payment.

---

# 17. Inventory Failure

If stock is unavailable:

```text
Inventory Service
      |
      | StockReservationFailed
      v
RabbitMQ
      |
      v
Order Service
```

Order status:

```text
PENDING
   |
   v
CANCELLED
```

Notification Service can also consume the failure event and send a customer notification.

---

# 18. Payment

Payment is a separate service.

```text
Payment Service
Spring Boot
```

Responsibilities:

- Create payment
- Track payment status
- Call payment provider
- Handle payment webhook
- Publish payment events

## Flow

```text
Order Service
      |
      | PaymentRequested
      v
RabbitMQ
      |
      v
Payment Service
      |
      v
Payment Provider
```

A mock payment provider can be used initially.

Stripe test mode can be introduced later.

---

# 19. Payment Success

```text
Payment Service
      |
      | PaymentCompleted
      v
RabbitMQ
      |
      v
Order Service
```

Order status:

```text
STOCK_RESERVED
       |
       v
PAID
       |
       v
CONFIRMED
```

Notification Service also consumes:

```text
PaymentCompleted
```

and sends a confirmation email.

---

# 20. Payment Failure

```text
Payment Service
      |
      | PaymentFailed
      v
RabbitMQ
      |
      v
Order Service
```

Then:

```text
PaymentFailed
      |
      v
Release Inventory
      |
      v
Cancel Order
```

Release flow:

```text
Order Service
      |
      | StockReleaseRequested
      v
RabbitMQ
      |
      v
Inventory Service
      |
      v
Release Reservation
      |
      v
StockReleased
```

This is a practical distributed compensation workflow.

---

# 21. Complete Checkout Workflow

```text
                        CUSTOMER
                           |
                           v
                        Nuxt.js
                           |
                           v
                         Nginx
                           |
                           v
                     Order Service
                           |
                           v
                    Create PENDING Order
                           |
                           v
                      OrderCreated
                           |
                           v
                        RabbitMQ
                           |
              +------------+------------+
              |                         |
              v                         v
         Inventory                 Notification
          Service                    Service
              |
              v
        Check / Reserve
              |
       +------+------+
       |             |
       v             v
 Reserved         Failed
       |             |
       v             v
StockReserved   ReservationFailed
       |
       v
 Order Service
       |
       v
Payment Service
       |
   +---+---+
   |       |
   v       v
Success  Failure
   |       |
   v       v
Payment  Release Stock
Completed   |
   |        v
   v      Cancel
Confirm
Order
```

---

# 22. Order Status

Suggested order lifecycle:

```text
PENDING
    |
    v
STOCK_RESERVED
    |
    v
PAYMENT_PENDING
    |
    v
PAID
    |
    v
CONFIRMED
    |
    v
PROCESSING
    |
    v
SHIPPED
    |
    v
DELIVERED
```

Failure states:

```text
CANCELLED
PAYMENT_FAILED
STOCK_FAILED
```

Later, shipping can become its own service.

---

# 23. Order Notifications

Notification Service:

```text
FastAPI
```

Consumes:

```text
OrderCreated
StockReservationFailed
PaymentCompleted
PaymentFailed
OrderCancelled
OrderShipped
OrderDelivered
```

Example:

```text
PaymentCompleted
      |
      v
RabbitMQ
      |
      v
Notification Service
      |
      v
Email
      |
      v
Mailpit
```

---

# 24. Mailpit

For local development:

```text
Notification Service
        |
        | SMTP
        v
     Mailpit
        |
        v
 Mailpit Web UI
```

Examples of emails:

```text
Welcome Email
Order Created
Payment Confirmation
Payment Failed
Order Cancelled
Order Shipped
Order Delivered
```

---

# 25. Background Jobs

Not every operation should block an HTTP request.

Good background-job examples:

```text
Send email
Generate invoice
Update search index
Process large imports
Generate reports
Clean expired reservations
Process failed notifications
```

Example:

```text
OrderCreated
     |
     v
RabbitMQ
     |
     v
Notification Service
     |
     v
Background Job
     |
     v
Send Email
```

---

# 26. Idempotency

Consumers must safely handle duplicate events.

Example:

```text
OrderCreated
OrderCreated
```

Without idempotency:

```text
Stock reserved twice
```

With idempotency:

```text
First event  -> Process
Second event -> Ignore
```

Use:

```text
processed_events

event_id
consumer
processed_at
```

Processing:

```text
Receive Event
     |
     v
Check event_id
     |
     +---- Already processed ----> Ignore
     |
     +---- New event
              |
              v
           Process
              |
              v
       Mark as processed
```

---

# 27. RabbitMQ Retry and Dead Letter Queue

If a consumer temporarily fails:

```text
Message
   |
   v
Consumer
   |
   +---- Failure
          |
          v
        Retry
          |
          v
        Retry
          |
          v
        Retry
```

After the configured number of attempts:

```text
Retry
  |
  v
Dead Letter Exchange
  |
  v
Dead Letter Queue
```

This is especially useful for:

- Email failures
- Temporary service failures
- External API failures

---

# 28. Redis Rate Limiting

Rate limiting can be applied at:

- API Gateway
- Authentication endpoints
- Public APIs
- Search endpoints

Example:

```text
GET /products
       |
       v
Nginx
       |
       v
Redis
       |
       +---- Allowed
       |
       +---- Limit exceeded
```

Example Redis key:

```text
rate:user:100
```

---

# 29. Redis Distributed Lock

Inventory is a good place to practice distributed locking.

Suppose:

```text
Stock = 10
```

Two requests arrive at the same time:

```text
Customer A -> Quantity 8
Customer B -> Quantity 5
```

Use a lock around the critical inventory operation:

```text
Request
   |
   v
Acquire Redis Lock
   |
   v
Read Stock
   |
   v
Reserve Stock
   |
   v
Release Lock
```

The database transaction and concurrency strategy should remain the primary protection; Redis locking is an additional distributed coordination mechanism to practice.

---

# 30. Cache Invalidation

When a product changes:

```text
Admin
  |
  v
Product Service
  |
  v
Update Product DB
  |
  v
Delete Redis Cache
  |
  v
Publish ProductUpdated
```

Example:

```text
product:123
```

should be invalidated after the product changes.

Otherwise users may receive stale information.

---

# 31. Admin Features

## Product Administration

```text
Admin
  |
  v
Nuxt
  |
  v
Nginx
  |
  v
Product Service
```

Features:

- Product CRUD
- Category CRUD
- Price management
- Variant management
- Product activation/deactivation

## Inventory Administration

```text
Admin
  |
  v
Inventory Service
```

Features:

- View stock
- Add stock
- Adjust stock
- View reservations
- View stock movements

## Order Administration

```text
Admin
  |
  v
Order Service
```

Features:

- Order list
- Order search
- Order details
- Order status
- Cancel order
- View payment status

---

# 32. Shipping — Future Service

Shipping does not need to be part of version 1.

Later:

```text
Shipping Service
```

Responsibilities:

- Shipping address
- Delivery provider
- Tracking number
- Shipment status

Events:

```text
ShipmentCreated
OrderShipped
OrderDelivered
```

Future flow:

```text
Order Confirmed
      |
      v
Shipping Service
      |
      v
Create Shipment
      |
      v
ShipmentCreated
      |
      v
Order Service
```

---

# 33. Inventory Reservation Expiration

A useful background-job exercise:

```text
StockReserved
      |
      v
Reservation expires after X minutes
      |
      v
Background Job
      |
      v
Check reservation
      |
      +---- Payment completed -> Keep
      |
      +---- Payment not completed
                    |
                    v
             Release Stock
```

This gives you practice with:

- Scheduled jobs
- Redis
- Database state
- RabbitMQ
- Compensation

---

# 34. Search Synchronization

Product changes should eventually reach the Search Service.

```text
Admin
  |
  v
Product Service
  |
  v
ProductUpdated
  |
  v
RabbitMQ
  |
  v
Search Service
  |
  v
Update Search Index
```

This demonstrates eventual consistency.

For a short period:

```text
Product DB = updated
Search Index = old
```

Eventually:

```text
Product DB = updated
Search Index = updated
```

---

# 35. Reporting / Analytics — Future Service

Later, add an Analytics Service.

It can consume:

```text
OrderCreated
PaymentCompleted
OrderCancelled
ProductViewed
ProductUpdated
```

Flow:

```text
Services
   |
   v
RabbitMQ
   |
   v
Analytics Service
   |
   v
Analytics DB
```

This is a good example of why events are useful: the Order Service does not need to know about Analytics.

---

# 36. Observability

All services should eventually expose:

- Health checks
- Structured logs
- Metrics
- Request IDs
- Event IDs

Target architecture:

```text
Services
   |
   +------> Logs
   |
   +------> Prometheus
   |
   +------> OpenTelemetry
                    |
                    v
                  Jaeger
                    |
                    v
                  Traces
```

Grafana can be used for dashboards.

---

# 37. Feature Development Order

## Phase 1 — Foundation

```text
Docker
PostgreSQL
Redis
RabbitMQ
Mailpit
Nginx
```

---

## Phase 2 — Authentication

```text
Auth Service
Register
Login
Logout
Profile
Roles
```

---

## Phase 3 — Product Catalog

```text
Product Service
Categories
Products
Variants
Pricing
Product APIs
```

Add:

```text
Redis Product Cache
```

---

## Phase 4 — Frontend

Build:

```text
Home
Products
Product Details
Login
Register
Profile
```

---

## Phase 5 — Cart

Implement:

```text
Add to Cart
Remove from Cart
Update Quantity
View Cart
```

---

## Phase 6 — Order

Implement:

```text
Checkout
Create Order
Order Details
Order History
```

Initially keep the workflow simple.

---

## Phase 7 — RabbitMQ

Introduce:

```text
OrderCreated
```

Connect:

```text
Order Service
     |
     v
RabbitMQ
     |
     +----> Inventory
     |
     +----> Notification
```

---

## Phase 8 — Inventory

Implement:

```text
Stock
Reservation
StockReserved
StockReservationFailed
StockReleased
```

---

## Phase 9 — Notifications

Implement:

```text
FastAPI
RabbitMQ Consumer
Email
Mailpit
Background Jobs
```

---

## Phase 10 — Payment

Add:

```text
Payment Service
PaymentCompleted
PaymentFailed
```

Then connect payment to the order workflow.

---

## Phase 11 — Reliability

Implement:

```text
Idempotency
Retries
Dead Letter Queue
Timeouts
Failure handling
```

---

## Phase 12 — Advanced Redis

Implement and test:

```text
Caching
Cache invalidation
Rate limiting
Distributed locks
Temporary data
```

---

## Phase 13 — Search

Add:

```text
Search Service
ProductUpdated
Search Index
Eventual Consistency
```

---

## Phase 14 — Observability

Add:

```text
Prometheus
Grafana
OpenTelemetry
Jaeger
Structured logging
```

---

# 38. Final Communication Map

## REST

Use REST when an immediate response is required:

```text
Nuxt
  |
  v
Nginx
  |
  +----> Auth Service
  |
  +----> Product Service
  |
  +----> Order Service
  |
  +----> Inventory Service
  |
  +----> Search Service
```

---

## RabbitMQ

Use RabbitMQ for events and asynchronous processing:

```text
OrderCreated
      |
      +----> Inventory
      |
      +----> Notification
      |
      +----> Analytics
```

```text
PaymentCompleted
      |
      +----> Order
      |
      +----> Notification
```

```text
ProductUpdated
      |
      +----> Search
```

---

## Redis

Use Redis for:

```text
Product Cache
Cart / Temporary Data
Rate Limiting
Distributed Locks
Frequently Accessed Data
```

---

## Background Jobs

Use jobs for:

```text
Email
Search Synchronization
Invoice Generation
Reports
Reservation Cleanup
Large Data Processing
```

---

# 39. Final Architecture

```text
                                  ┌─────────────────┐
                                  │    Nuxt.js      │
                                  │    Frontend     │
                                  └────────┬────────┘
                                           |
                                           v
                                  ┌─────────────────┐
                                  │      Nginx      │
                                  │   API Gateway   │
                                  └────────┬────────┘
                                           |
             ┌─────────────────────────────┼─────────────────────────────┐
             |                             |                             |
             v                             v                             v
      ┌──────────────┐             ┌──────────────┐             ┌──────────────┐
      │ Auth Service │             │Product Service│             │ Order Service│
      │   Laravel    │             │ Spring Boot  │             │   Laravel    │
      └──────┬───────┘             └──────┬───────┘             └──────┬───────┘
             |                            |                            |
             v                            v                            v
          auth_db                     product_db                    order_db
                                          |                            |
                                          v                            v
                                        Redis                       RabbitMQ
                                                                       |
                              ┌────────────────────────────────────────┼─────────────┐
                              |                                        |             |
                              v                                        v             v
                       ┌──────────────┐                        ┌──────────────┐ ┌──────────────┐
                       │  Inventory   │                        │Notification  │ │   Payment    │
                       │ Spring Boot  │                        │   FastAPI    │ │ Spring Boot  │
                       └──────┬───────┘                        └──────┬───────┘ └──────┬───────┘
                              |                                       |                |
                              v                                       v                v
                       inventory_db                                Mailpit        payment_db


                         Product Events
                              |
                              v
                         ┌──────────────┐
                         │Search Service│
                         │   FastAPI    │
                         └──────┬───────┘
                                |
                                v
                           Search Index


                    ┌──────────────────────────────────────┐
                    │          Observability                │
                    │                                      │
                    │ Prometheus | Grafana | OpenTelemetry │
                    │                         |            │
                    │                       Jaeger         │
                    └──────────────────────────────────────┘
```

---

# 40. What Each Tool Teaches

| Technology | What We Practice |
|---|---|
| Laravel | Auth, orders, business APIs |
| Spring Boot | Product, inventory, payment services |
| FastAPI | Lightweight notification/search services |
| Nuxt.js | Microservice-based frontend |
| Nginx | API Gateway and routing |
| PostgreSQL | Database-per-service |
| Redis | Cache, rate limiting, locks |
| RabbitMQ | Events and async communication |
| Mailpit | Local email infrastructure |
| Background Jobs | Long-running/async processing |
| Docker | Local distributed environment |
| Prometheus | Metrics |
| Grafana | Dashboards |
| OpenTelemetry | Distributed telemetry |
| Jaeger | Distributed tracing |

---

# 41. Core Learning Principle

Do not add a technology only because it is popular.

Each technology should solve a real problem.

For example:

```text
Product API is slow
        |
        v
Introduce Redis Cache
```

```text
Email should not delay checkout
        |
        v
Introduce RabbitMQ + Notification Service
```

```text
Two services need to react to an order
        |
        v
Introduce OrderCreated Event
```

```text
Messages sometimes fail
        |
        v
Introduce Retry + DLQ
```

```text
Duplicate event causes duplicate processing
        |
        v
Introduce Idempotency
```

```text
Two customers compete for the same stock
        |
        v
Practice Transactions + Concurrency + Distributed Locking
```

```text
Payment fails after stock reservation
        |
        v
Introduce Compensation / Saga-style Workflow
```

This makes the project a practical microservices learning environment rather than just a collection of technologies.
