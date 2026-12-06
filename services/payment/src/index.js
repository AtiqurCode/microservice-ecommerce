import { createApp } from "./app.js";
import { config, assertStripeConfigured } from "./config.js";
import { migrate, pool } from "./db.js";
import { describePaymentConfig } from "./routes.js";

async function main() {
  await migrate();

  // Boot even without Stripe so /health works; session create will 503.
  if (config.stripeSecretKey) {
    assertStripeConfigured();
  } else {
    console.warn("[payment] STRIPE_SECRET_KEY missing — checkout sessions will fail until set.");
  }

  const app = createApp();
  app.listen(config.port, "0.0.0.0", () => {
    console.log(`[payment] listening on :${config.port}`);
    console.log("[payment] config", describePaymentConfig());
  });
}

main().catch(async (error) => {
  console.error("[payment] failed to start:", error);
  await pool.end().catch(() => {});
  process.exit(1);
});
