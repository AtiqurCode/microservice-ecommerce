import { Router } from "express";
import { config } from "./config.js";
import {
  createCheckoutSession,
  getPaymentForOrder,
  handleStripeWebhook,
  markOrderPaymentFailed,
} from "./paymentService.js";
import { stripe } from "./stripeClient.js";

export const routes = Router();

routes.get("/health", (_req, res) => {
  res.json({
    status: "ok",
    service: "payment",
    stripe: Boolean(stripe),
  });
});

/**
 * Order service calls this at checkout.
 * Body: { orderId, amountCents, currency?, customerEmail?, customerName?, items? }
 */
routes.post("/api/payments/sessions", async (req, res) => {
  try {
    const payment = await createCheckoutSession(req.body || {});
    res.status(201).json(payment);
  } catch (error) {
    res.status(error.status || 500).json({
      message: error.message || "Could not create checkout session",
    });
  }
});

routes.get("/api/payments/orders/:orderId", async (req, res) => {
  try {
    const payment = await getPaymentForOrder(req.params.orderId);
    res.json(payment);
  } catch (error) {
    res.status(error.status || 500).json({
      message: error.message || "Payment lookup failed",
    });
  }
});

/**
 * Called when the shopper abandons Stripe (cancel_url).
 * publish:false — Order already releases stock itself to avoid double-handling.
 */
routes.post("/api/payments/orders/:orderId/fail", async (req, res) => {
  try {
    const reason = req.body?.reason || "cancelled";
    const payment = await markOrderPaymentFailed(req.params.orderId, reason, {
      publish: false,
    });
    res.json(payment);
  } catch (error) {
    res.status(error.status || 500).json({
      message: error.message || "Could not mark payment failed",
    });
  }
});

/**
 * Stripe sends events here. Must use raw body for signature verification.
 * Mounted in app.js with express.raw before json parser.
 */
export async function stripeWebhookHandler(req, res) {
  try {
    const signature = req.headers["stripe-signature"];
    if (!signature) {
      return res.status(400).json({ message: "Missing stripe-signature header" });
    }
    const result = await handleStripeWebhook(req.body, signature);
    res.json(result);
  } catch (error) {
    console.error("[payment] webhook error:", error.message);
    res.status(error.status || 400).json({ message: error.message });
  }
}

export function describePaymentConfig() {
  return {
    frontendUrl: config.frontendUrl,
    currency: config.currency,
    stripeConfigured: Boolean(stripe),
    webhookConfigured: Boolean(config.stripeWebhookSecret),
  };
}
