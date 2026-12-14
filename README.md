# Northline — Ecommerce Microservices

Shop, cart, Stripe Checkout, stock reservation, and admin — one Docker Compose stack. Each service owns its database, talks over **HTTP** or **RabbitMQ**, and never reads another service’s tables.

| | |
|---|---|
| **Shop** | http://localhost:8080 |
| **Admin** | http://localhost:8080/admin |
| **Shopper** | `demo@shop.test` / `password` |
| **Admin user** | `admin@northline.test` / `password` |
| **Test card** | `4242 4242 4242 4242` · any future expiry · any CVC |

Plans: `docs/` · Agent rules: `AGENT.md` · Payment: `services/payment/README.md`

---

## Demo

Full walkthrough: browse the catalog, add to bag, pay with Stripe (test mode), land on a confirmed order, then open admin.

[![E-Commerce Microservices Application Demo with Stripe — Watch Video](https://www.loom.com/v1/videos/3aacb6b9ca0c4501ab3e2849bdae6ae5/thumbnail.gif)](https://www.loom.com/share/3aacb6b9ca0c4501ab3e2849bdae6ae5)

**[Watch the demo](https://www.loom.com/share/3aacb6b9ca0c4501ab3e2849bdae6ae5)** — E-Commerce Microservices Application Demo with Stripe.

The same path, as stills. Checkout only flips to **Confirmed** after the Stripe webhook, not when the success page loads.

<table>
<tr>
<td width="50%" valign="top">
<img src="screenshots/Ecomerce%20Home%20Page.png" alt="Northline home — category aisles and on-sale products">
<br><strong>Home</strong> — categories and the sale grid. Catalog is Product; search box hits Search.
</td>
<td width="50%" valign="top">
<img src="screenshots/Ecomerce%20Product%20Details%20Page.png" alt="Product detail for noise-canceling headphones">
<br><strong>Product</strong> — price, rating, stock left, add to bag. Stock count comes from Inventory.
</td>
</tr>
<tr>
<td width="50%" valign="top">
<img src="screenshots/Ecomerce%20cart%20Page.png" alt="Cart with order summary and Pay with Stripe">
<br><strong>Bag</strong> — Order owns the cart. <em>Pay with Stripe</em> creates the order, holds stock, then redirects.
</td>
<td width="50%" valign="top">
<img src="screenshots/Ecomerce%20order%20payment%20Page.png" alt="Stripe Checkout in test mode for the bag total">
<br><strong>Stripe Checkout</strong> — hosted by Stripe. Payment stores the session; it does not charge the card itself.
</td>
</tr>
<tr>
<td width="50%" valign="top">
<img src="screenshots/Ecomerce%20order%20details%20Page.png" alt="Confirmed order with paid line items">
<br><strong>Order</strong> — <em>Confirmed</em> after <code>PaymentCompleted</code>. Receipt is in Mailpit (<code>:8025</code>).
</td>
<td width="50%" valign="top">
<img src="screenshots/Ecomerce%20Admin%20Dashboard%20Page.png" alt="Admin overview of products, stock, orders, and Stripe revenue">
<br><strong>Admin</strong> — catalog, stock, orders, Stripe rows, and activity. Each card is a different service.
</td>
</tr>
</table>

### What to click

1. Log in as `demo@shop.test` / `password`.
2. Open a product, add it to the bag, **Pay with Stripe**.
3. Pay with `4242 4242 4242 4242`. You should land on the order page with **Confirmed**.
4. Open [Mailpit](http://localhost:8025) for the receipt.
5. Log in as `admin@northline.test` / `password` and check **Overview**, **Orders**, and **Payments**.

If the order stays unpaid, the webhook forwarder is not running. See [Stripe](#stripe-required-for-checkout) below.

### Where the interesting code is

| You want to see | Open |
|---|---|
| Shop + admin UI | `frontend/ecomerce-web` |
| Gateway routes | `infrastructure/nginx/default.conf` |
| Create order + start Checkout | `services/order/app/Http/Controllers/OrderController.php` |
| Stripe session + webhook | `services/payment/src/paymentService.js` |
| Hold stock on `OrderCreated` | `services/inventory/src/main/java/com/example/inventory/OrderCreatedListener.java` |
| Confirm or fail the order | `services/order/app/Console/Commands/ConsumePaymentEvents.php` |
| Confirmation email | `services/notification/app/main.py` |

---

## Table of contents

- [Demo](#demo) — video, screenshots, click path, code map
- [Quick start](#1-quick-start)
- [Requirements & stack](#2-requirements--stack)
- [Repository structure](#3-repository-structure)
- [Architecture overview](#4-architecture-overview)
- [How services communicate](#5-how-services-communicate)
- [Databases](#6-databases)
- [URLs, ports & tooling](#7-urls-ports--tooling)
- [Day-to-day commands](#8-day-to-day-commands)
- [Troubleshooting](#9-troubleshooting)
- [Further reading](#10-further-reading)

---

## 1. Quick start

```bash
cp .env.example .env
docker compose up --build
```

Detached: `docker compose up --build -d`

Open **http://localhost:8080**. First build is slow (Maven / Composer / pnpm). After code changes, rebuild only what changed:

```bash
docker compose up -d --build auth
```

`.env.example` values are fine for local Docker. Override `AUTH_APP_KEY` / `ORDER_APP_KEY` if you want stable sessions across rebuilds.

### Stripe (required for checkout)

1. Add test keys to `.env`:

```bash
STRIPE_SECRET_KEY=sk_test_...        # or rk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...
```

2. Forward webhooks (separate terminal while the stack runs):

```bash
stripe listen \
  --events checkout.session.completed,checkout.session.async_payment_succeeded,checkout.session.async_payment_failed,checkout.session.expired,payment_intent.payment_failed \
  --forward-to localhost:8080/payments/webhooks/stripe
```

Use the printed `whsec_...` as `STRIPE_WEBHOOK_SECRET`, then `docker compose up -d --build payment`.

3. Test card: `4242 4242 4242 4242`, any future expiry, any CVC.

Details: `services/payment/README.md`.

---

## 2. Requirements & stack

### What you need on the host

| Requirement | Details |
|---|---|
| Docker Desktop / Engine | Compose v2+ |
| Free disk | ~10+ GB (images + build cache) |
| Free ports | `8080`, `5432`, `6379`, `5672`, `15672`, `3000`, `5050`, `8025`, `8083`, `8001–8005`, `8081–8082` |
| PHP / Java / Python / Node | **Not required** — they run inside containers |
| Stripe CLI (optional) | For local webhook forwarding |

Stop Herd (or anything else) if those ports are already bound.

### Technology stack

| Layer | Technology |
|---|---|
| Frontend | Nuxt 4, Vue, Nuxt UI |
| Auth / Order | Laravel 13, PHP 8.4, Sanctum |
| Product / Inventory | Spring Boot, Java 21 |
| Notification / Search | FastAPI, Python 3.13 |
| Payment | Express (Node 22) + Stripe Checkout |
| API gateway | Nginx |
| Databases | PostgreSQL 16 (database-per-service) |
| Cache / locks / idempotency | Redis 7 |
| Async messaging | RabbitMQ 3.13 (topic exchanges) |
| Local email | Mailpit |
| Admin UIs | pgAdmin, Redis Commander |

**Out of scope for now:** Kubernetes, Prometheus / Grafana.

---

## 3. Repository structure

```text
ecomerce/
├── docs/                                 # Architecture & feature plans
│   ├── ecommerce-microservices-architecture-plan.md
│   └── ecommerce-features-and-communications-plan.md
├── frontend/
│   └── ecomerce-web/                     # Nuxt 4 — shop + admin UI
├── services/
│   ├── auth/                             # Laravel — users, Sanctum, password reset
│   ├── product/                          # Spring Boot — catalog & categories
│   ├── order/                            # Laravel — carts & orders
│   ├── inventory/                        # Spring Boot — stock & reservations
│   ├── notification/                     # FastAPI — email on events (no DB)
│   ├── search/                           # FastAPI — product search index (no DB)
│   └── payment/                          # Express + Stripe — Checkout Sessions
├── infrastructure/
│   ├── nginx/default.conf                # Gateway routes
│   ├── postgres/init/                    # Creates the five service databases
│   └── pgadmin/                          # Prewired server list
├── docker-compose.yml
├── .env.example
├── AGENT.md
└── README.md
```

---

## 4. Architecture overview

### High-level diagram

```mermaid
flowchart TB
  Browser["Browser / Nuxt"]
  Nginx["Nginx gateway :8080"]

  Auth["Auth — Laravel"]
  Product["Product — Spring"]
  Order["Order — Laravel"]
  Inventory["Inventory — Spring"]
  Payment["Payment — Express / Stripe"]
  Notification["Notification — FastAPI"]
  Search["Search — FastAPI"]
  Stripe["Stripe Checkout"]

  MQ["RabbitMQ"]
  Redis["Redis"]
  Mail["Mailpit"]

  Browser --> Nginx
  Nginx --> Auth
  Nginx --> Product
  Nginx --> Order
  Nginx --> Inventory
  Nginx --> Payment
  Nginx --> Search
  Nginx --> Notification
  Nginx --> Browser

  Auth --> auth_db[(auth_db)]
  Product --> product_db[(product_db)]
  Order --> order_db[(order_db)]
  Inventory --> inventory_db[(inventory_db)]
  Payment --> payment_db[(payment_db)]

  Order -.->|HTTP create session| Payment
  Payment --> Stripe
  Stripe -->|webhook| Payment
  Browser --> Stripe

  Auth --> MQ
  Product --> MQ
  Order --> MQ
  Inventory --> MQ
  Payment --> MQ
  MQ --> Inventory
  MQ --> Order
  MQ --> Notification
  MQ --> Search

  Product --- Redis
  Inventory --- Redis
  Notification --- Redis
  Notification --> Mail
```

### Design principles

1. **Database-per-service** — one Postgres instance, five databases; no cross-DB queries.
2. **Sync via HTTP** — browser → Nginx → service; service-to-service HTTP only when an immediate answer is required.
3. **Async via RabbitMQ** — side effects after the fact (stock, payment result, confirm, email, search reindex).
4. **Auth** — Laravel Sanctum tokens; admin APIs on Product / Inventory call Auth `GET /api/me`.
5. **Payment** — Stripe Checkout Sessions; fulfillment from webhooks (`PaymentCompleted` / `PaymentFailed`).
6. **Notification** — no database; processed event IDs in Redis.
7. **Search** — no database; in-memory index, bootstrapped from Product + updated by events.

### Service map

| Service | Tech | Owns | Gateway paths | Messaging |
|---|---|---|---|---|
| **auth** | Laravel | Users, roles, Sanctum, password reset | `/auth/api/*`, `/auth/up` | Publishes `UserUpdated` → `user.events` |
| **product** | Spring Boot | Categories, products | `/products/api/*`, `/products/health` | Publishes `ProductUpdated` / `CategoryUpdated` → `product.events` |
| **order** | Laravel | Carts, orders | `/orders/api/*`, `/orders/up` | Publishes `OrderCreated` / `OrderConfirmed`; consumes stock + payment events |
| **inventory** | Spring Boot | Stock, reservations, movements | `/inventory/api/*`, `/inventory/health` | Consumes `OrderCreated`; publishes `StockReserved` / `StockReservationFailed` |
| **payment** | Express + Stripe | Checkout sessions, payment status | `/payments/api/*`, `/payments/health`, `/payments/webhooks/stripe` | Publishes `PaymentCompleted` / `PaymentFailed` → `payment.events` |
| **notification** | FastAPI | Email delivery | `/notifications/health` | Consumes `order.confirmed` → Mailpit |
| **search** | FastAPI | Product search | `/search/api/*`, `/search/health` | Consumes `product.updated` |
| **frontend** | Nuxt 4 | Shop + admin UI | `/` | — |
| **nginx** | Nginx | Single entry point | `:8080` | — |

---

## 5. How services communicate

Two channels only:

| Mode | When | Mechanism |
|---|---|---|
| **Sync** | Need an answer now | HTTP / REST |
| **Async** | Side effect later | RabbitMQ topic exchanges |

Services **never** share tables or join across databases.

### 5.1 Browser → Nginx → service (sync)

All UI traffic goes to **http://localhost:8080**. Nginx strips the prefix and proxies:

| Public path | Upstream |
|---|---|
| `/auth/api/*` | Auth `:8000` |
| `/products/api/*` | Product `:8080` |
| `/orders/api/*` | Order `:8000` |
| `/inventory/api/*` | Inventory `:8080` |
| `/search/api/*` | Search `:8000` |
| `/payments/api/*` | Payment `:8000` |
| `/payments/webhooks/stripe` | Payment webhook |
| `/notifications/health` | Notification |
| `/` | Nuxt frontend |

### 5.2 Service → service HTTP (sync, internal)

Docker DNS names (`auth`, `product`, …). Used only when the caller needs an immediate response:

```mermaid
flowchart LR
  Order --> Auth
  Product --> Auth
  Inventory --> Auth
  Order --> Product
  Order --> Payment
  Search --> Product
  Order -.-> Inventory
```

| Caller | Callee | Endpoint / purpose |
|---|---|---|
| Order | Auth | `GET /api/me` — validate Sanctum token |
| Product | Auth | `GET /api/me` — gate admin catalog writes |
| Inventory | Auth | `GET /api/me` — gate admin stock APIs |
| Order | Product | `GET /api/products/{id}` — price/name snapshot at checkout |
| Order | Payment | `POST /api/payments/sessions` — start Stripe Checkout |
| Search | Product | Catalog API — cold-start search index |
| Order | Inventory | `POST /api/inventory/release` — release stock after payment failure |

### 5.3 RabbitMQ events (async)

```mermaid
flowchart LR
  Auth -->|"user.updated"| UE[user.events]
  Product -->|"product.updated"| PE[product.events]
  Order -->|"order.created / order.confirmed"| OE[order.events]
  Inventory -->|"stock.reserved / failed"| IE[inventory.events]
  Payment -->|"payment.completed / failed"| PayE[payment.events]

  OE -->|"order.created"| Inventory
  IE -->|"stock.*"| Order
  PayE -->|"payment.*"| Order
  OE -->|"order.confirmed"| Notification
  PE -->|"product.updated"| Search
```

| Event | Exchange / routing key | Publisher | Consumer | Effect |
|---|---|---|---|---|
| `UserUpdated` | `user.events` / `user.updated` | Auth | *(none wired yet)* | Profile change signal |
| `ProductUpdated` | `product.events` / `product.updated` | Product | Search | Refresh search index |
| `CategoryUpdated` | `product.events` / `category.updated` | Product | — | Category change signal |
| `OrderCreated` | `order.events` / `order.created` | Order | Inventory | Reserve / hold stock while paying |
| `StockReserved` | `inventory.events` / `stock.reserved` | Inventory | Order | Keep awaiting payment (stock held) |
| `StockReservationFailed` | `inventory.events` / `stock.reservation.failed` | Inventory | Order | Mark `stock_failed` |
| `PaymentCompleted` | `payment.events` / `payment.completed` | Payment | Order | Mark `confirmed` → publish `OrderConfirmed` |
| `PaymentFailed` | `payment.events` / `payment.failed` | Payment | Order | Mark `payment_failed` + release stock |
| `OrderConfirmed` | `order.events` / `order.confirmed` | Order | Notification | Email customer (Mailpit) |

Event envelope (typical):

```json
{
  "event_id": "uuid",
  "event_type": "OrderCreated",
  "occurred_at": "ISO-8601",
  "source": "order-service",
  "version": 1,
  "data": {}
}
```

### 5.4 Checkout → Stripe → confirm saga

Checkout creates the order, starts Stripe Checkout, and holds stock. Confirmation waits for the **Stripe webhook** (not the success page alone).

```mermaid
sequenceDiagram
  actor User
  participant FE as Nuxt
  participant GW as Nginx
  participant O as Order
  participant Pay as Payment
  participant Stripe as Stripe
  participant MQ as RabbitMQ
  participant I as Inventory
  participant N as Notification

  User->>FE: Pay with Stripe
  FE->>GW: POST /orders/api/orders
  GW->>O: Create order
  O->>Pay: POST /api/payments/sessions
  Pay->>Stripe: checkout.sessions.create
  Pay-->>O: checkoutUrl
  O->>MQ: OrderCreated
  O-->>FE: 201 + checkout_url
  FE->>Stripe: Redirect to hosted Checkout

  MQ->>I: OrderCreated
  I->>I: Hold stock
  I->>MQ: StockReserved

  User->>Stripe: Pay (4242…)
  Stripe->>Pay: webhook checkout.session.completed
  Pay->>MQ: PaymentCompleted

  MQ->>O: PaymentCompleted
  O->>O: status → confirmed
  O->>MQ: OrderConfirmed
  MQ->>N: OrderConfirmed
  N->>N: Email → Mailpit
  Stripe-->>FE: Redirect /orders/:id?paid=1
```

### 5.5 Redis & Mailpit roles

| Component | Used for |
|---|---|
| **Redis** | Product caching, inventory locks, notification idempotency keys — **not** the service message bus |
| **Mailpit** | Local SMTP sink for notification emails (UI on `:8025`) |

---

## 6. Databases

One Postgres container. Init script `infrastructure/postgres/init/01-create-databases.sql` creates:

| Database | Owner |
|---|---|
| `auth_db` | auth |
| `product_db` | product |
| `order_db` | order |
| `inventory_db` | inventory |
| `payment_db` | payment |

If Postgres was already initialized before `payment_db` existed:

```bash
docker compose exec postgres psql -U ecommerce -c "CREATE DATABASE payment_db;"
```

Default credentials (`.env.example`): user / password / bootstrap DB = `ecommerce` / `ecommerce` / `ecommerce`.

### `auth_db`

| Table | Purpose |
|---|---|
| `users` | `id`, `name`, `email`, `password`, `role` (`customer` / `admin`), `phone`, `address`, timestamps |
| `password_reset_tokens` | Email + token |
| `sessions` | Session driver |
| `personal_access_tokens` | Sanctum API tokens |
| `cache` / `jobs` / … | Laravel framework tables |

### `product_db` (JPA `ddl-auto=update`)

| Table | Purpose |
|---|---|
| `categories` | `id`, unique `name` |
| `products` | `name`, `description`, `price`, `compare_at_price`, `image_url`, `rating`, `review_count`, `active`, `variants` (JSON string), `category_id` |

### `order_db`

| Table | Purpose |
|---|---|
| `carts` | Unique `user_id` |
| `cart_items` | `cart_id`, `product_id`, `quantity` |
| `orders` | `user_id`, `status`, `total`, `customer_email`, `customer_name` |
| `order_items` | Snapshot: `product_id`, `name`, `price`, `quantity`, `image_url` |
| `jobs` / `cache` / … | Laravel queues & cache |

### `inventory_db` (JPA)

| Table | Purpose |
|---|---|
| `inventory_items` | Unique `product_id`, `quantity` |
| `stock_reservations` | PK `order_id`, `status` |
| `stock_movements` | `product_id`, `delta`, `reason`, optional `order_id`, `created_at` |

### `payment_db`

| Table | Purpose |
|---|---|
| `payments` | `order_id` (unique), `amount_cents`, `currency`, `status`, Stripe session / PaymentIntent ids, `checkout_url` |
| `processed_stripe_events` | Webhook idempotency (`event_id`) |

### No dedicated database

- **notification** — Redis for processed event IDs; SMTP → Mailpit  
- **search** — in-memory index only  

---

## 7. URLs, ports & tooling

### App & health (via gateway)

| What | URL |
|---|---|
| Shop | http://localhost:8080 |
| Admin | http://localhost:8080/admin |
| Auth | http://localhost:8080/auth/up |
| Product | http://localhost:8080/products/health |
| Order | http://localhost:8080/orders/up |
| Inventory | http://localhost:8080/inventory/health |
| Notification | http://localhost:8080/notifications/health |
| Search | http://localhost:8080/search/health |
| Payment | http://localhost:8080/payments/health |

### Infra UIs

| What | URL | Credentials |
|---|---|---|
| RabbitMQ | http://localhost:15672 | `ecommerce` / `ecommerce` |
| pgAdmin | http://localhost:5050 | `admin@example.com` / `ecommerce` |
| Redis Commander | http://localhost:8083 | — |
| Mailpit | http://localhost:8025 | — |

### Host ports

| Port | Service |
|---|---|
| `8080` | Nginx gateway (**use this**) |
| `3000` | Frontend (direct) |
| `8001` / `8002` | Auth / Order |
| `8081` / `8082` | Product / Inventory |
| `8003` / `8004` / `8005` | Notification / Search / Payment |
| `5432` | Postgres |
| `6379` | Redis |
| `5672` / `15672` | RabbitMQ AMQP / UI |
| `5050` | pgAdmin |
| `8083` | Redis Commander |
| `8025` / `1025` | Mailpit UI / SMTP |

---

## 8. Day-to-day commands

```bash
docker compose ps                 # status
docker compose logs -f            # all logs
docker compose logs -f order      # one service
docker compose up -d --build auth # rebuild one service
docker compose down               # stop (keep volumes)
docker compose down -v            # stop + wipe Postgres / Redis / RabbitMQ volumes
```

---

## 9. Troubleshooting

| Symptom | What to try |
|---|---|
| Port already in use | Stop Herd / local Postgres / Redis / anything on `8080` / `5432` / `6379` |
| Disk full / build I/O errors | Free space; `docker builder prune` or `docker system prune`, then retry `docker compose up --build` |
| Service unhealthy | `docker compose logs <service>` — Laravel migrates on boot; Spring has a longer `start_period` |
| Email not arriving | Check Mailpit http://localhost:8025 and notification logs |
| Search empty after restart | Search is in-memory; it bootstraps from Product and listens for `product.updated` |
| Checkout 502 / no Stripe URL | Set `STRIPE_SECRET_KEY` in `.env`, rebuild `payment` |
| Paid in Stripe but order stuck | Forward webhooks with `stripe listen`; set `STRIPE_WEBHOOK_SECRET` |
| `payment_db` does not exist | `docker compose exec postgres psql -U ecommerce -c "CREATE DATABASE payment_db;"` |

---

## 10. Further reading

- `services/payment/README.md` — Stripe keys, webhook forwarding, test card  
- `docs/ecommerce-microservices-architecture-plan.md` — phases, boundaries, patterns  
- `docs/ecommerce-features-and-communications-plan.md` — feature → service / Redis / RabbitMQ map  
- `AGENT.md` — conventions for agents working in this repo  
