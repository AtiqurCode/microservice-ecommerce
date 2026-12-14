/**
 * All config comes from environment (Docker Compose injects these).
 */
function required(name, fallback = undefined) {
  const value = process.env[name] ?? fallback;
  if (value === undefined || value === "") {
    throw new Error(`Missing required env: ${name}`);
  }
  return value;
}

export const config = {
  port: Number(process.env.PORT || 8000),
  databaseUrl:
    process.env.DATABASE_URL ||
    `postgres://${process.env.POSTGRES_USER || "ecommerce"}:${process.env.POSTGRES_PASSWORD || "ecommerce"}@${process.env.POSTGRES_HOST || "postgres"}:5432/${process.env.POSTGRES_DB || "payment_db"}`,
  stripeSecretKey: process.env.STRIPE_SECRET_KEY || "",
  stripeWebhookSecret: process.env.STRIPE_WEBHOOK_SECRET || "",
  frontendUrl: (process.env.FRONTEND_URL || "http://localhost:8080").replace(/\/$/, ""),
  currency: (process.env.PAYMENT_CURRENCY || "usd").toLowerCase(),
  authServiceUrl: (
    process.env.AUTH_SERVICE_URL || "http://auth:8000"
  ).replace(/\/$/, ""),
  rabbitmq: {
    host: process.env.RABBITMQ_HOST || "rabbitmq",
    port: Number(process.env.RABBITMQ_PORT || 5672),
    user: process.env.RABBITMQ_USER || "ecommerce",
    password: process.env.RABBITMQ_PASSWORD || "ecommerce",
  },
};

export function assertStripeConfigured() {
  required("STRIPE_SECRET_KEY", config.stripeSecretKey || undefined);
}
