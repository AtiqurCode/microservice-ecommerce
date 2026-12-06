# Payment service (Express + Stripe)

Independent microservice that owns `payment_db` and talks to Stripe.

## What it does

1. **Order calls** `POST /api/payments/sessions` at checkout → creates a Stripe Checkout Session.
2. Shopper pays on Stripe-hosted Checkout.
3. **Stripe webhooks** hit `POST /webhooks/stripe`.
4. On success/failure the service publishes `PaymentCompleted` / `PaymentFailed` on RabbitMQ (`payment.events`).

Fulfillment is driven by webhooks, not by the success URL alone.

## Layout

```text
src/
  index.js           boot + migrate
  app.js             Express app
  config.js          env
  db.js              Postgres (payment_db)
  stripeClient.js    Stripe SDK instance
  paymentService.js  create session + webhook fulfill
  events.js          RabbitMQ publisher
  routes.js          HTTP routes
```

## Local Stripe setup

### Install Stripe CLI (Windows)

```bash
winget install --id Stripe.StripeCli -e
```

Open a **new** terminal after install (PATH refresh), then:

```bash
stripe login
```

### Keys + webhook forwarding

1. Put a **test** secret key in the root `.env`:

```bash
STRIPE_SECRET_KEY=sk_test_...   # or rk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...
```

2. Forward webhooks while the stack is up (keep this terminal open):

```bash
stripe listen \
  --events checkout.session.completed,checkout.session.async_payment_succeeded,checkout.session.async_payment_failed,checkout.session.expired,payment_intent.payment_failed \
  --forward-to localhost:8080/payments/webhooks/stripe
```

Paste the printed `whsec_...` into `STRIPE_WEBHOOK_SECRET`, then:

```bash
docker compose up -d --build payment
```

3. Card for test mode: `4242 4242 4242 4242`, any future expiry, any CVC.

## Health

http://localhost:8080/payments/health
