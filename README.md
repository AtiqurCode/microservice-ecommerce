# Northline — Ecommerce Microservices

Learning monorepo for a production-inspired ecommerce shop (**Northline**).  
Everything runs through **Docker Compose**. Services own their own databases, talk over HTTP or RabbitMQ, and never share tables.

Deep-dive plans live in `docs/`. Agent conventions live in `AGENT.md`.

---

## Requirements

| Requirement | Details |
|---|---|
| Docker Desktop / Engine | With Compose v2+ |
| Free disk | ~10+ GB recommended (images + build cache) |
| Ports free | `8080`, `5432`, `6379`, `5672`, `15672`, `3000`, `5050`, `8025`, `8083`, `8001–8004`, `8081–8082` |
| Host tools | **Not required** — PHP / Java / Python / Node run inside containers |

Stop Herd (or anything else) if those ports are already bound.

**Stack**

| Layer | Tech |
|---|---|
| Frontend | Nuxt 4 + Vue + Nuxt UI |
| Auth / Order | Laravel 13, PHP 8.4, Sanctum |
| Product / Inventory | Spring Boot (Java 21) |
| Notification / Search | FastAPI (Python 3.13) |
| Gateway | Nginx |
| Data | PostgreSQL 16 (database-per-service) |
| Cache / locks / idempotency | Redis 7 |
| Events | RabbitMQ 3.13 (topic exchanges) |
| Local mail | Mailpit |
| Admin UIs | pgAdmin, Redis Commander |

**Out of scope (for now):** Payment service, Kubernetes, Prometheus/Grafana.

---

## Full structure

```text
ecomerce/
├── docs/                              # Architecture & feature plans
│   ├── ecommerce-microservices-architecture-plan.md
│   └── ecommerce-features-and-communications-plan.md
├── frontend/
│   └── ecomerce-web/                  # Nuxt 4 shop + admin UI
├── services/
│   ├── auth/                          # Laravel — users, Sanctum, password reset
│   ├── product/                       # Spring Boot — catalog & categories
│   ├── order/                         # Laravel — carts & orders
│   ├── inventory/                     # Spring Boot — stock & reservations
│   ├── notification/                  # FastAPI — email on events (no DB)
│   └── search/                        # FastAPI — product search index (no DB)
├── infrastructure/
│   ├── nginx/default.conf             # API gateway routes
│   ├── postgres/init/                 # Creates auth_db, product_db, order_db, inventory_db
│   └── pgadmin/                       # Prewired server list
├── docker-compose.yml
├── .env.example
├── AGENT.md
└── README.md
```

---

## Microservices & architecture

### High-level

```text
                         ┌──────────────────┐
                         │  Nuxt frontend   │
                         │  (ecomerce-web)  │
                         └────────┬─────────┘
                                  │
                                  ▼
                         ┌──────────────────┐
                         │      Nginx       │  :8080
                         │   API Gateway    │
                         └────────┬─────────┘
          ┌───────────┬───────────┼───────────┬───────────┬───────────┐
          ▼           ▼           ▼           ▼           ▼           ▼
       Auth        Product      Order     Inventory  Notification   Search
     Laravel     Spring Boot   Laravel   Spring Boot   FastAPI     FastAPI
          │           │           │           │           │           │
          ▼           ▼           ▼           ▼           │           │
       auth_db    product_db   order_db  inventory_db    │           │
                                          ▲               │           │
                                          │               ▼           ▼
                                     RabbitMQ          Mailpit    (in-memory
                                     + Redis                       index)
```

### Principles

1. **Database-per-service** — one Postgres instance, four databases; no cross-DB queries.
2. **Sync via REST** — browser → Nginx → service; service-to-service HTTP where needed (e.g. Order → Auth/Product/Inventory, Search → Product bootstrap).
3. **Async via RabbitMQ** — topic exchanges; consumers are idempotent where it matters.
4. **Auth** — Laravel Sanctum tokens; admin APIs on Product/Inventory validate via Auth `GET /api/me`.
5. **Notification** — no database; processed event IDs in Redis.
6. **Search** — no database; in-memory index fed by Product events (+ bootstrap from Product API).

### Service map

| Service | Tech | Owns | Sync API (via gateway) | Events |
|---|---|---|---|---|
| **auth** | Laravel | Users, roles, Sanctum tokens, password reset | `/auth/api/*`, `/auth/up` | Publishes `UserUpdated` → `user.events` |
| **product** | Spring Boot | Categories, products | `/products/api/*`, `/products/health` | Publishes `ProductUpdated`, `CategoryUpdated` → `product.events` |
| **order** | Laravel | Carts, orders | `/orders/api/*`, `/orders/up` | Publishes `OrderCreated`, `OrderConfirmed` → `order.events`; consumes stock events |
| **inventory** | Spring Boot | Stock levels, reservations, movements | `/inventory/api/*`, `/inventory/health` | Consumes `OrderCreated`; publishes `StockReserved` / `StockReservationFailed` → `inventory.events` |
| **notification** | FastAPI | Email delivery | `/notifications/health` | Consumes `order.confirmed` → Mailpit |
| **search** | FastAPI | Product search | `/search/api/*`, `/search/health` | Consumes `product.updated` |
| **frontend** | Nuxt 4 | Shop + admin UI | `/` | — |
| **nginx** | Nginx | Single entry | `:8080` | — |

### Checkout / stock flow (simplified)

```text
Checkout
  → Order creates order + publishes OrderCreated (order.events)
  → Inventory reserves stock → StockReserved / StockReservationFailed (inventory.events)
  → Order confirms → OrderConfirmed (order.events)
  → Notification emails customer (Mailpit)
```

### Host ports (compose)

| Port | Service |
|---|---|
| 8080 | Nginx gateway (use this) |
| 3000 | Frontend (direct) |
| 8001 / 8002 | Auth / Order |
| 8081 / 8082 | Product / Inventory |
| 8003 / 8004 | Notification / Search |
| 5432 | Postgres |
| 6379 | Redis |
| 5672 / 15672 | RabbitMQ AMQP / management UI |
| 5050 | pgAdmin |
| 8083 | Redis Commander |
| 8025 / 1025 | Mailpit UI / SMTP |

---

## Database structures

One Postgres container. Init script (`infrastructure/postgres/init/01-create-databases.sql`) creates:

| Database | Owner service |
|---|---|
| `auth_db` | auth |
| `product_db` | product |
| `order_db` | order |
| `inventory_db` | inventory |

Default credentials (from `.env.example`): `ecommerce` / `ecommerce`.

### `auth_db`

| Table | Purpose |
|---|---|
| `users` | `id`, `name`, `email`, `password`, `role` (`customer`/`admin`), `phone`, `address`, timestamps |
| `password_reset_tokens` | Email + token for reset |
| `sessions` | Session driver |
| `personal_access_tokens` | Sanctum API tokens |
| `cache` / `cache_locks` / `jobs` / `job_batches` / `failed_jobs` | Laravel framework |

### `product_db` (JPA `ddl-auto=update`)

| Table | Purpose |
|---|---|
| `categories` | `id`, unique `name` |
| `products` | `id`, `name`, `description`, `price`, `compare_at_price`, `image_url`, `rating`, `review_count`, `active`, `variants` (JSON string), `category_id` |

### `order_db`

| Table | Purpose |
|---|---|
| `carts` | `id`, unique `user_id` |
| `cart_items` | `cart_id`, `product_id`, `quantity` (unique per cart+product) |
| `orders` | `user_id`, `status`, `total`, `customer_email`, `customer_name` |
| `order_items` | Snapshot: `product_id`, `name`, `price`, `quantity`, `image_url` |
| `jobs` / `cache` / … | Laravel queues & cache |

### `inventory_db` (JPA)

| Table | Purpose |
|---|---|
| `inventory_items` | `product_id` (unique), `quantity` |
| `stock_reservations` | PK `order_id`, `status` |
| `stock_movements` | `product_id`, `delta`, `reason`, optional `order_id`, `created_at` |

### No dedicated DB

- **notification** — Redis keys for processed event IDs; SMTP → Mailpit.
- **search** — in-memory index only.

---

## Running instructions

### 1. Clone & env

```bash
cp .env.example .env
```

Keys in `.env.example` are fine for local Docker. Override `AUTH_APP_KEY` / `ORDER_APP_KEY` if you want stable sessions across rebuilds.

### 2. Start the stack

```bash
docker compose up --build
```

Detached:

```bash
docker compose up --build -d
```

First build is slow (Maven, Composer, pnpm). Images copy source in — after code changes, rebuild the affected service:

```bash
docker compose up -d --build auth
```

### 3. Open the app

| What | URL |
|---|---|
| Shop (Northline) | http://localhost:8080 |
| Admin | http://localhost:8080/admin |
| Auth health | http://localhost:8080/auth/up |
| Product health | http://localhost:8080/products/health |
| Order health | http://localhost:8080/orders/up |
| Inventory health | http://localhost:8080/inventory/health |
| Notification health | http://localhost:8080/notifications/health |
| Search health | http://localhost:8080/search/health |
| RabbitMQ UI | http://localhost:15672 — `ecommerce` / `ecommerce` |
| pgAdmin | http://localhost:5050 — `admin@example.com` / `ecommerce` |
| Redis UI | http://localhost:8083 |
| Mailpit | http://localhost:8025 |

**Seeded accounts**

- Shopper: `demo@shop.test` / `password`
- Admin: `admin@northline.test` / `password`

### 4. Day-to-day commands

```bash
docker compose ps              # status
docker compose logs -f         # all logs
docker compose logs -f order   # one service
docker compose down            # stop (keep volumes)
docker compose down -v         # stop + wipe DB/Redis/RabbitMQ volumes
```

### 5. Troubleshooting

- **Port already in use** — stop Herd / local Postgres / Redis / anything on `8080`/`5432`/`6379`.
- **Disk full / build I/O errors** — free space (Docker WSL disk grows fast); `docker builder prune` / `docker system prune` if needed, then retry `docker compose up --build`.
- **Service unhealthy** — `docker compose logs <service>`; Laravel migrates on boot, Spring starts slower (`start_period` is intentional).

---

## Further reading

- `docs/ecommerce-microservices-architecture-plan.md` — phases, boundaries, patterns
- `docs/ecommerce-features-and-communications-plan.md` — feature → service / Redis / RabbitMQ map
- `AGENT.md` — conventions for agents working in this repo
