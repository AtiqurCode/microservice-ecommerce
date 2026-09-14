# Agent instructions

This is a learning ecommerce **monorepo**. Follow `docs/ecommerce-microservices-architecture-plan.md`. Do not invent extra services.

## Non-negotiables

- Run everything through **Docker Compose**. Do not assume Herd/local PHP/Java/Python are the runtime.
- **PostgreSQL only**. No SQLite, no MySQL. Database-per-service = separate databases, not separate Postgres containers.
- One Postgres instance, four databases: `auth_db`, `product_db`, `order_db`, `inventory_db`.
- Notification has **no database**. Processed event IDs live in Redis.
- A service never queries another service's database.
- Do **not** commit unless the user asks. Never `--no-verify`. Never push unless asked.
- Stay in the current phase. Do not skip ahead to Payment, Kubernetes, Prometheus, or "while we're here" refactors.

## Current phase

**Phase 8+ — Admin + events.** Sanctum (not JWT). Search service, async stock reservation, password reset. Still no Payment / K8s / Prometheus.

## Layout (actual folders, not the plan's names)

```text
frontend/ecomerce-web     Nuxt 4
services/auth             Laravel 13  (API; ignore Livewire UI)
services/product          Spring Boot
services/order            Laravel 13  (API; ignore Livewire UI)
services/inventory        Spring Boot
services/notification     FastAPI
services/search           FastAPI
infrastructure/           nginx, postgres init
docker-compose.yml
```

## Local URLs

| What | URL |
|---|---|
| Frontend via gateway | http://localhost:8080/ |
| Auth | http://localhost:8080/auth/up |
| Product | http://localhost:8080/products/health |
| Order | http://localhost:8080/orders/up |
| Inventory | http://localhost:8080/inventory/health |
| Notification | http://localhost:8080/notifications/health |
| Search | http://localhost:8080/search/health |
| RabbitMQ UI | http://localhost:15672 (ecommerce / ecommerce) |
| Postgres UI (pgAdmin) | http://localhost:5050 (admin@example.com / ecommerce) |
| Redis UI | http://localhost:8083 |
| Mailpit UI | http://localhost:8025 |
| Postgres (host) | localhost:5432 |

Stop Herd (or anything on 8080/5432/6379) if a bind fails.

## Docker conventions

- Root `docker-compose.yml` is the only way we start the stack.
- Images copy source in (Windows-friendly). Code change ⇒ `--build`.
- Compose env overrides service `.env` files. Host `.env` files are for optional non-Docker work only.
- Laravel: PHP 8.4 (lockfile/Symfony 8), `pdo_pgsql`, migrate on boot, `php artisan serve`.
- Spring: JDBC to Postgres, JPA `ddl-auto=update` locally. Admin APIs gated via Auth Sanctum (`GET /api/me`). Public catalog stays open.
- Pin image tags. Do not use Sail as the orchestrator.

## Commands

```bash
cp .env.example .env   # first time only; keys can stay as generated
docker compose up --build
docker compose ps
docker compose logs -f
docker compose down
```

Rebuild one service: `docker compose up -d --build auth`

## After Phase 1

Phase 2 Auth API (register/login/profile) → Phase 3 Product → Phase 4 Nuxt → Phase 5 Order → events/inventory/notification.

When implementing a service: add its API routes, keep health working, talk over HTTP or RabbitMQ, never shared DB tables.
