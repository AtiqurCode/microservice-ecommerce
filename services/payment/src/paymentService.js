import { config } from "./config.js";
import {
  findPaymentById,
  findPaymentByOrderId,
  findPaymentBySessionId,
  insertPayment,
  listPayments,
  listStripeEvents,
  markStripeEventProcessed,
  updatePayment,
} from "./db.js";
import { publishPaymentCompleted, publishPaymentFailed } from "./events.js";
import { requireStripe } from "./stripeClient.js";

/**
 * Create (or reuse) a Stripe Checkout Session for an order.
 *
 * Called by Order service at checkout time over HTTP.
 */
export async function createCheckoutSession(input) {
  const stripe = requireStripe();
  const orderId = Number(input.orderId);
  if (!orderId) {
    const err = new Error("orderId is required");
    err.status = 422;
    throw err;
  }

  const amountCents = Number(input.amountCents);
  if (!Number.isInteger(amountCents) || amountCents < 50) {
    const err = new Error("amountCents must be an integer >= 50");
    err.status = 422;
    throw err;
  }

  const existing = await findPaymentByOrderId(orderId);
  if (existing?.status === "paid") {
    // Never return a completed Checkout URL — Stripe shows "You're all done here".
    return toPublic({ ...existing, checkout_url: null });
  }

  // Only reuse a Stripe session that is still `open`. Completed/expired URLs
  // show Stripe's "You're all done here" page — mint a fresh session instead.
  if (
    existing?.status === "pending" &&
    existing.stripe_session_id &&
    existing.checkout_url &&
    !input.forceNew
  ) {
    try {
      const live = await stripe.checkout.sessions.retrieve(
        existing.stripe_session_id,
      );

      if (live.status === "open" && live.url) {
        if (live.url !== existing.checkout_url) {
          const updated = await updatePayment(orderId, {
            checkout_url: live.url,
          });
          return toPublic(updated);
        }
        return toPublic(existing);
      }

      if (
        live.status === "complete" &&
        live.payment_status &&
        live.payment_status !== "unpaid"
      ) {
        // Session already paid (webhook may have been missed). Sync + notify Order.
        const paid = await updatePayment(orderId, {
          status: "paid",
          checkout_url: null,
          stripe_payment_intent_id:
            typeof live.payment_intent === "string"
              ? live.payment_intent
              : live.payment_intent?.id || null,
        });
        await publishPaymentCompleted({
          order_id: paid.order_id,
          payment_id: paid.id,
          amount_cents: paid.amount_cents,
          currency: paid.currency,
          email: paid.customer_email,
          name: paid.customer_name,
          stripe_session_id: paid.stripe_session_id,
        });
        return toPublic({ ...paid, checkout_url: null });
      }
      // expired / complete+unpaid → fall through and create a new session
    } catch (error) {
      console.warn(
        "[payment] could not retrieve session, creating a new one:",
        error.message,
      );
    }
  }

  const currency = (input.currency || config.currency).toLowerCase();
  const lineItems = buildLineItems(input.items, amountCents, currency);

  const session = await stripe.checkout.sessions.create({
    mode: "payment",
    line_items: lineItems,
    customer_email: input.customerEmail || undefined,
    client_reference_id: String(orderId),
    metadata: {
      order_id: String(orderId),
    },
    payment_intent_data: {
      metadata: {
        order_id: String(orderId),
      },
    },
    // Keep USD fixed — adaptive pricing showed a BDT/USD chooser and hid the
    // card form until a currency was picked (and broke headless fills).
    adaptive_pricing: { enabled: false },
    // Card-only so Checkout expands the number/expiry/CVC fields instead of
    // an accordion of wallets that automation can't fill.
    payment_method_types: ["card"],
    success_url: `${config.frontendUrl}/orders/${orderId}?paid=1`,
    cancel_url: `${config.frontendUrl}/orders/${orderId}?cancelled=1`,
  });

  const row = existing
    ? await updatePayment(orderId, {
        amount_cents: amountCents,
        currency,
        status: "pending",
        customer_email: input.customerEmail || null,
        customer_name: input.customerName || null,
        stripe_session_id: session.id,
        checkout_url: session.url,
        failure_reason: null,
      })
    : await insertPayment({
        orderId,
        amountCents,
        currency,
        status: "pending",
        customerEmail: input.customerEmail || null,
        customerName: input.customerName || null,
        stripeSessionId: session.id,
        checkoutUrl: session.url,
      });

  return toPublic(row);
}

export async function getPaymentForOrder(orderId) {
  const row = await findPaymentByOrderId(Number(orderId));
  if (!row) {
    const err = new Error("Payment not found");
    err.status = 404;
    throw err;
  }
  return toPublic(row);
}

/**
 * Stripe webhook entry. Verifies signature, then fulfills from events
 * (never from the success page alone).
 */
export async function handleStripeWebhook(rawBody, signature) {
  const stripe = requireStripe();
  if (!config.stripeWebhookSecret) {
    const err = new Error("STRIPE_WEBHOOK_SECRET is not set");
    err.status = 503;
    throw err;
  }

  let event;
  try {
    event = stripe.webhooks.constructEvent(
      rawBody,
      signature,
      config.stripeWebhookSecret,
    );
  } catch (cause) {
    const err = new Error(`Webhook signature failed: ${cause.message}`);
    err.status = 400;
    throw err;
  }

  const already = await markStripeEventProcessed(event.id, event.type);
  if (already) {
    return { ok: true, duplicate: true };
  }

  switch (event.type) {
    case "checkout.session.completed":
    case "checkout.session.async_payment_succeeded":
      await onSessionPaid(event.data.object);
      break;
    case "checkout.session.async_payment_failed":
    case "checkout.session.expired":
      await onSessionFailed(event.data.object, event.type);
      break;
    case "payment_intent.payment_failed":
      await onPaymentIntentFailed(event.data.object);
      break;
    default:
      break;
  }

  return { ok: true };
}

/**
 * Mark a payment failed from Order cancel-payment (shopper left Stripe).
 * Does not publish PaymentFailed again if Order already released stock —
 * still publishes so consumers stay consistent when called from webhooks.
 */
export async function markOrderPaymentFailed(orderId, reason = "cancelled", { publish = true } = {}) {
  const payment = await findPaymentByOrderId(Number(orderId));
  if (!payment) {
    const err = new Error("Payment not found");
    err.status = 404;
    throw err;
  }
  if (payment.status === "paid") {
    return toPublic(payment);
  }
  if (payment.status === "failed" || payment.status === "cancelled") {
    return toPublic(payment);
  }

  const updated = await updatePayment(payment.order_id, {
    status: "failed",
    failure_reason: reason,
  });

  if (publish) {
    await publishPaymentFailed({
      order_id: updated.order_id,
      payment_id: updated.id,
      amount_cents: updated.amount_cents,
      currency: updated.currency,
      email: updated.customer_email,
      name: updated.customer_name,
      reason,
    });
  }

  return toPublic(updated);
}

async function onSessionPaid(session) {
  // Delayed methods can fire checkout.session.completed while still unpaid.
  if (session.payment_status === "unpaid") {
    return;
  }

  const orderId = Number(session.metadata?.order_id || session.client_reference_id);
  let payment = orderId
    ? await findPaymentByOrderId(orderId)
    : await findPaymentBySessionId(session.id);

  if (!payment) {
    return;
  }
  if (payment.status === "paid") {
    return;
  }

  payment = await updatePayment(payment.order_id, {
    status: "paid",
    stripe_session_id: session.id,
    stripe_payment_intent_id:
      typeof session.payment_intent === "string"
        ? session.payment_intent
        : session.payment_intent?.id || null,
    checkout_url: session.url || payment.checkout_url,
  });

  await publishPaymentCompleted({
    order_id: payment.order_id,
    payment_id: payment.id,
    amount_cents: payment.amount_cents,
    currency: payment.currency,
    email: payment.customer_email,
    name: payment.customer_name,
    stripe_session_id: payment.stripe_session_id,
  });
}

async function onSessionFailed(session, reason) {
  const orderId = Number(session.metadata?.order_id || session.client_reference_id);
  const payment = orderId
    ? await findPaymentByOrderId(orderId)
    : await findPaymentBySessionId(session.id);

  if (!payment || payment.status === "paid") {
    return;
  }

  await markOrderPaymentFailed(payment.order_id, reason, { publish: true });
}

async function onPaymentIntentFailed(paymentIntent) {
  const orderId = Number(paymentIntent.metadata?.order_id);
  if (!orderId) {
    return;
  }

  const payment = await findPaymentByOrderId(orderId);
  if (!payment || payment.status === "paid" || payment.status === "failed") {
    return;
  }

  await updatePayment(orderId, {
    stripe_payment_intent_id: paymentIntent.id,
  });

  const reason =
    paymentIntent.last_payment_error?.message ||
    "payment_intent.payment_failed";

  await markOrderPaymentFailed(orderId, reason, { publish: true });
}

function buildLineItems(items, amountCents, currency) {
  if (Array.isArray(items) && items.length > 0) {
    return items.map((item) => ({
      quantity: Number(item.quantity) || 1,
      price_data: {
        currency,
        unit_amount: Number(item.unitAmountCents),
        product_data: {
          name: String(item.name || "Item").slice(0, 200),
        },
      },
    }));
  }

  // Fallback: one line for the whole order total.
  return [
    {
      quantity: 1,
      price_data: {
        currency,
        unit_amount: amountCents,
        product_data: { name: "Northline order" },
      },
    },
  ];
}

function toPublic(row) {
  const status = row.status;
  return {
    id: row.id,
    orderId: row.order_id,
    amountCents: row.amount_cents,
    currency: row.currency,
    status,
    customerEmail: row.customer_email,
    customerName: row.customer_name,
    // Completed sessions must not be reused as redirect targets.
    checkoutUrl: status === "paid" || status === "failed" ? null : row.checkout_url,
    stripeSessionId: row.stripe_session_id,
    stripePaymentIntentId: row.stripe_payment_intent_id,
    failureReason: row.failure_reason,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

export async function listPaymentsForAdmin(query = {}) {
  const rows = await listPayments(query);
  return rows.map(toPublic);
}

export async function getPaymentById(id) {
  const row = await findPaymentById(Number(id));
  if (!row) {
    const err = new Error("Payment not found");
    err.status = 404;
    throw err;
  }
  return toPublic(row);
}

export async function listStripeEventsForAdmin(query = {}) {
  const rows = await listStripeEvents(query);
  return rows.map((row) => ({
    eventId: row.event_id,
    eventType: row.event_type,
    processedAt: row.processed_at,
  }));
}
