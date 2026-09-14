# Ecommerce microservices

Everything runs in Docker. See `AGENT.md` for conventions.

```bash
cp .env.example .env
docker compose up --build
```

Open http://localhost:8080 — Northline shop.

- Shopper: `demo@shop.test` / `password`
- Admin: `admin@northline.test` / `password` → http://localhost:8080/admin

| Path | Service |
|---|---|
| `/` | Nuxt frontend |
| `/auth/up` | Laravel auth |
| `/products/health` | Spring product |
| `/orders/up` | Laravel order |
| `/inventory/health` | Spring inventory |
| `/notifications/health` | FastAPI notification |
| http://localhost:15672 | RabbitMQ (ecommerce / ecommerce) |
| http://localhost:5050 | pgAdmin (admin@example.com / ecommerce) |
| http://localhost:8083 | Redis Commander |
| http://localhost:8025 | Mailpit |
