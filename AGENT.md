# Agent instructions

This is a learning ecommerce **monorepo**. Follow `docs/ecommerce-microservices-architecture-plan.md`. Do not invent extra services.

## Non-negotiables

- Run everything through **Docker Compose**. Do not assume Herd/local PHP/Java/Python are the runtime.
- **PostgreSQL only**. No SQLite, no MySQL. Database-per-service = separate databases, not separate Postgres containers.
- One Postgres instance, five databases: `auth_db`, `product_db`, `order_db`, `inventory_db`, `payment_db`.
- Notification has **no database**. Processed event IDs live in Redis.
- A service never queries another service's database.
- Stay in the current phase. Do not skip ahead to Kubernetes, Prometheus, or "while we're here" refactors.

## Git identity (non-negotiable)

Every commit and every push in this repo is **AtiqurCode**, never an agent.

```bash
git config user.name "AtiqurCode"
git config user.email "atqur9@gmail.com"
```

- Author **and** committer must be `AtiqurCode <atqur9@gmail.com>`. Set local repo config before the first commit in a session.
- Do **not** commit or push as Cursor, Claude, Copilot, or any other agent. GitHub contributor graphs count `Co-authored-by` trailers — never add them.
- If the tooling injects `Co-authored-by: Cursor <cursoragent@cursor.com>` (or Claude, etc.), strip it **before** the commit is pushed. Amend only that unpushed HEAD if needed.
- Messages read like a person wrote them. No `feat:` / `chore:` bot prefixes unless this repo already uses them. Match `git log` style.
- Split by feature. Do not dump the working tree into 1–2 giant commits.
- Commit on **`master`** if it exists, otherwise the current branch. Do not open a side branch for a normal save unless asked.
- Ask first if there are merge conflicts. Do not invent a rebase to “fix” them.
- Do **not** commit unless the user asks. Never `--no-verify`. Never push unless asked. Never `--force` to `master`/`main` unless the user explicitly wants history rewritten.

## Current phase

**Phase 9 — Payment.** Sanctum (not JWT). Search, async stock reservation, password reset, Stripe Checkout via the Node payment service. Still no K8s / Prometheus.

## Layout (actual folders, not the plan's names)

```text
frontend/ecomerce-web     Nuxt 4
services/auth             Laravel 13  (API; ignore Livewire UI)
services/product          Spring Boot
services/order            Laravel 13  (API; ignore Livewire UI)
services/inventory        Spring Boot
services/notification     FastAPI
services/search           FastAPI
services/payment          Express + Stripe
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
| Payment | http://localhost:8080/payments/health |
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
