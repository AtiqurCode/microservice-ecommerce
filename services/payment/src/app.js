import express from "express";
import { routes, stripeWebhookHandler } from "./routes.js";

export function createApp() {
  const app = express();

  // Webhook needs the raw bytes for Stripe signature verification.
  app.post(
    "/webhooks/stripe",
    express.raw({ type: "application/json" }),
    stripeWebhookHandler,
  );

  app.use(express.json({ limit: "1mb" }));
  app.use(routes);

  app.use((err, _req, res, _next) => {
    console.error("[payment] unhandled:", err);
    res.status(500).json({ message: "Internal error" });
  });

  return app;
}
